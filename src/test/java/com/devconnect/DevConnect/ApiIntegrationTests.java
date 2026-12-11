package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:api;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.jpa.hibernate.ddl-auto=create-drop"})
class ApiIntegrationTests {
    @LocalServerPort int port;
    @Autowired DeveloperRepository developers;
    @Autowired ProjectRepository projects;
    @Autowired SkillRepository skills;
    final HttpClient client = HttpClient.newHttpClient();
    final JsonMapper json = JsonMapper.builder().build();
    Long javaId;

    @BeforeEach void reset() {
        projects.deleteAll(); developers.deleteAll(); skills.deleteAll();
        javaId = skills.saveAndFlush(new Skill("Java", "Language")).getId();
    }
    HttpResponse<String> call(String method, String path, Object body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path));
        builder.header("Content-Type", "application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
    JsonNode expect(int status, String method, String path, Object body) throws Exception {
        var response = call(method, path, body);
        assertEquals(status, response.statusCode(), response.body());
        return json.readTree(response.body());
    }
    Map<String, Object> developerBody(String email, String phone) {
        var body = new HashMap<String, Object>();
        body.put("name", "Kavya"); body.put("email", email); body.put("phoneNumber", phone);
        body.put("bio", "Backend developer"); body.put("yearsOfExperience", 2.5);
        body.put("githubUrl", "https://github.com/example");
        body.put("skillIds", List.of(javaId, javaId));
        return body;
    }
    JsonNode createDeveloper(String email, String phone) throws Exception {
        return expect(201, "POST", "/developers", developerBody(email, phone));
    }
    long id(JsonNode node) { return node.get("id").longValue(); }
    Map<String, Object> projectBody(long owner, long member) {
        return new HashMap<>(Map.of("projectTitle", "DevConnect", "description", "API project",
                "ownerId", owner, "techStackIds", List.of(javaId, javaId),
                "githubUrl", "https://github.com/example/project",
                "members", List.of(Map.of("developerId", member, "role", "CONTRIBUTOR"))));
    }
    @Test void developerLifecycleUsesDtosAndPreservesServerFields() throws Exception {
        var original = createDeveloper("kavya@example.com", "+919876543210");
        long id = id(original);
        assertEquals(2.5, original.get("yearsOfExperience").doubleValue());
        assertEquals(1, original.get("skills").size());
        assertFalse(original.has("projectsOwned"));
        assertFalse(original.has("projectsEnrolled"));
        assertEquals(original, expect(200, "GET", "/developers/" + id, null));
        assertEquals(1, expect(200, "GET", "/developers", null).size());
        var put = developerBody("kavya@example.com", "+919876543210");
        put.put("name", "Updated"); put.remove("githubUrl"); put.remove("skillIds");
        var replaced = expect(200, "PUT", "/developers/" + id, put);
        assertEquals(0, replaced.get("skills").size());
        assertTrue(replaced.get("githubUrl").isNull());
        assertEquals(original.get("createdAt"), replaced.get("createdAt"));
        var patch = new HashMap<String, Object>();
        patch.put("bio", "New bio"); patch.put("name", null);
        var updated = expect(200, "PATCH", "/developers/" + id, patch);
        assertEquals(replaced.get("name"), updated.get("name"));
        assertEquals(replaced.get("email"), updated.get("email"));
        assertEquals(replaced.get("yearsOfExperience"), updated.get("yearsOfExperience"));
        assertEquals(original.get("createdAt"), updated.get("createdAt"));
        assertEquals(id, developers.findById(id).orElseThrow().getDeveloperId());
        assertEquals("New bio", developers.findById(id).orElseThrow().getBio());
    }
    @Test void projectLifecycleReplacesCollectionsAndPreservesMembershipTimestamp() throws Exception {
        long owner = id(createDeveloper("owner@example.com", "+919876543210"));
        long member = id(createDeveloper("member@example.com", "+919876543211"));
        var original = expect(201, "POST", "/projects", projectBody(owner, member));
        long id = id(original);
        assertEquals(1, original.get("techStack").size());
        assertFalse(original.has("owner"));
        assertFalse(original.get("members").get(0).has("project"));
        assertEquals(original, expect(200, "GET", "/projects/" + id, null));
        var updated = expect(200, "PATCH", "/projects/" + id, Map.of("description", "Changed"));
        assertEquals(original.get("projectTitle"), updated.get("projectTitle"));
        assertEquals(original.get("members"), updated.get("members"));
        assertEquals(original.get("createdAt"), updated.get("createdAt"));
        var body = projectBody(owner, member);
        body.put("projectTitle", "Replacement");
        body.put("techStackIds", List.of()); body.remove("githubUrl");
        body.put("members", List.of(Map.of("developerId", member, "role", "MENTOR")));
        var replaced = expect(200, "PUT", "/projects/" + id, body);
        assertEquals(original.get("members").get(0).get("joinedAt"),
                replaced.get("members").get(0).get("joinedAt"));
        assertEquals(0, replaced.get("techStack").size());
        assertTrue(replaced.get("githubUrl").isNull());
        var cleared = expect(200, "PATCH", "/projects/" + id, Map.of("members", List.of()));
        assertEquals(0, cleared.get("members").size());
        assertEquals(0, expect(200, "GET", "/projects/developers/" + member, null).size());
        assertEquals(1, expect(200, "GET", "/developers/" + owner, null).get("activeProjectCount").longValue());
    }
    @Test void skillSearchesAndDeveloperRelationshipAreDistinct() throws Exception {
        long owner = id(createDeveloper("owner@example.com", "+919876543210"));
        long member = id(createDeveloper("member@example.com", "+919876543211"));
        var body = projectBody(owner, member);
        body.put("members", List.of(Map.of("developerId", owner, "role", "OWNER"),
                Map.of("developerId", member, "role", "CONTRIBUTOR")));
        expect(201, "POST", "/projects", body);
        assertEquals(2, expect(200, "GET", "/developers/search?skill=jAvA", null).size());
        assertEquals(1, expect(200, "GET", "/projects/search?skill=JAVA", null).size());
        assertEquals(0, expect(200, "GET", "/developers/search?skill=Rust", null).size());
        assertEquals(0, expect(200, "GET", "/projects/search?skill=Rust", null).size());
        assertEquals(1, expect(200, "GET", "/projects/developers/" + owner, null).size());
        assertEquals(1, expect(200, "GET", "/projects/developers/" + member, null).size());
    }
    @Test void missingResourcesAndInvalidRelationshipsAre404() throws Exception {
        expect(404, "GET", "/developers/999999", null);
        expect(404, "GET", "/projects/999999", null);
        expect(404, "GET", "/projects/developers/999999", null);
        expect(404, "PUT", "/developers/999999", developerBody("a@example.com", "+919876543210"));
        expect(404, "PATCH", "/developers/999999", Map.of("name", "Test"));
        expect(404, "PUT", "/projects/999999", projectBody(999999, 999999));
        expect(404, "PATCH", "/projects/999999", Map.of("projectTitle", "Test"));
        expect(404, "POST", "/projects", projectBody(999999, 999999));
        var invalidSkill = developerBody("a@example.com", "+919876543210");
        invalidSkill.put("skillIds", List.of(999999));
        expect(404, "POST", "/developers", invalidSkill);
        assertEquals(0, developers.count());
        long owner = id(createDeveloper("owner@example.com", "+919876543210"));
        expect(404, "POST", "/projects", projectBody(owner, 999999));
        assertEquals(0, projects.count());
    }
    @Test void duplicateEmailPhoneAndMembershipReturn409AndRollback() throws Exception {
        long first = id(createDeveloper("first@example.com", "+919876543210"));
        long second = id(createDeveloper("second@example.com", "+919876543211"));
        expect(409, "POST", "/developers", developerBody("FIRST@example.com", "+919876543212"));
        expect(409, "POST", "/developers", developerBody("third@example.com", "+919876543210"));
        expect(409, "PATCH", "/developers/" + second, Map.of("email", "first@example.com"));
        expect(409, "PUT", "/developers/" + second, developerBody("first@example.com", "+919876543211"));
        assertEquals("second@example.com", developers.findById(second).orElseThrow().getEmail());
        var body = projectBody(first, second);
        body.put("members", List.of(Map.of("developerId", second, "role", "MENTOR"),
                Map.of("developerId", second, "role", "CONTRIBUTOR")));
        expect(409, "POST", "/projects", body);
        assertEquals(0, projects.count());
    }
    @Test void emptyListsAndIncompletePutsAreHandled() throws Exception {
        assertEquals(0, expect(200, "GET", "/developers", null).size());
        assertEquals(0, expect(200, "GET", "/projects", null).size());
        long owner = id(createDeveloper("owner@example.com", "+919876543210"));
        long id = id(expect(201, "POST", "/projects", projectBody(owner, owner)));
        expect(400, "PUT", "/developers/" + owner, Map.of("name", "Missing required fields"));
        expect(400, "PUT", "/projects/" + id, Map.of("projectTitle", "Missing required fields"));
        expect(400, "POST", "/developers", Map.of());
        var patch = new HashMap<String, Object>(); patch.put("description", null);
        var before = expect(200, "GET", "/projects/" + id, null);
        assertEquals(before, expect(200, "PATCH", "/projects/" + id, patch));
        assertEquals(before, expect(200, "PATCH", "/projects/" + id, Map.of()));
    }
    @Test void generatedFieldsAndUnknownPropertiesAreRejected() throws Exception {
        var body = developerBody("a@example.com", "+919876543210");
        body.put("id", 700);
        expect(400, "POST", "/developers", body);
        long owner = id(createDeveloper("a@example.com", "+919876543210"));
        var project = projectBody(owner, owner);
        project.put("createdAt", "2000-01-01T00:00:00");
        expect(400, "POST", "/projects", project);
        expect(400, "PATCH", "/developers/" + owner, Map.of("createdAt", "2000-01-01T00:00:00"));
    }
    @Test void ownerTransferAndFailedPatchPreserveData() throws Exception {
        long owner = id(createDeveloper("owner@example.com", "+919876543210"));
        long member = id(createDeveloper("member@example.com", "+919876543211"));
        long project = id(expect(201, "POST", "/projects", projectBody(owner, member)));
        expect(200, "PATCH", "/projects/" + project, Map.of("ownerId", member));
        assertEquals(0, expect(200, "GET", "/developers/" + owner, null).get("activeProjectCount").longValue());
        assertEquals(1, expect(200, "GET", "/developers/" + member, null).get("activeProjectCount").longValue());
        expect(404, "PATCH", "/projects/" + project, Map.of("description", "Should rollback", "techStackIds", List.of(999999)));
        assertEquals("API project", projects.findById(project).orElseThrow().getDescription());
        expect(400, "PATCH", "/projects/" + project,
                Map.of("members", List.of(Map.of("developerId", owner, "role", "OWNER"))));
    }
}
