import com.example.approval.ApprovalWorkflowApplication;
import com.mongodb.client.MongoClients;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.nio.file.Path;
import org.bson.Document;

public class Demo8081 {
    public static void main(String[] args) throws Exception {
        var server = new MongoServer(new MemoryBackend());
        var address = server.bind();
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        String uri = "mongodb://127.0.0.1:" + address.getPort() + "/approval_flow_db";
        try (var client = MongoClients.create(uri)) {
            var db = client.getDatabase("approval_flow_db");
            var json = new ObjectMapper();
            for (String name : new String[]{"users", "requests"}) {
                var rows = json.readTree(Path.of("sample-data", name + ".json").toFile());
                for (var row : rows) db.getCollection(name).insertOne(Document.parse(row.toString()));
            }
        } catch (Exception e) {
            server.shutdownNow();
            throw e;
        }
        try {
            ApprovalWorkflowApplication.main(new String[]{"--spring.data.mongodb.uri=" + uri,
                "--server.address=127.0.0.1", "--server.port=8081", "--spring.config.name=demo"});
            System.out.println("Demo ready at http://localhost:8081/swagger-ui/index.html");
        } catch (Throwable e) {
            server.shutdownNow();
            throw e;
        }
    }
}

