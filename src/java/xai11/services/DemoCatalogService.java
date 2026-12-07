package xai11.services;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptStatementFailedException;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemoCatalogService {

    private static final EncodedResource SCRIPT = new EncodedResource(
            new ClassPathResource("demo/demo-catalog.sql"), StandardCharsets.UTF_8);

    private final JdbcTemplate jdbc;

    public DemoCatalogService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void load() {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                ScriptUtils.executeSqlScript(connection, SCRIPT);
                return null;
            });
        } catch (ScriptStatementFailedException failure) {
            if (failure.getMostSpecificCause() instanceof SQLException sql
                    && sql.getSQLState() != null && sql.getSQLState().startsWith("23")) {
                throw new DataIntegrityViolationException("Demo catalog conflicts with existing data", failure);
            }
            throw failure;
        }
    }
}
