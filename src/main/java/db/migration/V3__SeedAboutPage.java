package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;

public class V3__SeedAboutPage extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        String json;
        try (InputStream input = V3__SeedAboutPage.class.getResourceAsStream("/db/migration/about-seed.json")) {
            if (input == null) {
                throw new IllegalStateException("About seed content is missing");
            }
            json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "INSERT INTO about_page (id, draft_content, published_content, draft_updated_at, published_at) VALUES (1, ?::jsonb, ?::jsonb, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        )) {
            statement.setString(1, json);
            statement.setString(2, json);
            statement.executeUpdate();
        }
    }
}
