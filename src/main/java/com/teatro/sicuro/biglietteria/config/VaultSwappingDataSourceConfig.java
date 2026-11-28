package com.teatro.sicuro.biglietteria.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.vault.core.VaultTemplate;
import org.springframework.vault.support.VaultResponse;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Configuration
public class VaultSwappingDataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(VaultSwappingDataSourceConfig.class);

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    // Path Vault per credenziali dinamiche (NON è un segreto)
    @Value("${app.vault.dbcreds.path:database/creds/biglietteria-dyn}")
    private String dbCredsPath;

    // Ogni quanto ruotare (per test 120000=2 min, poi 480000=8 min)
    @Value("${app.db.rotateDelayMs:120000}")
    private long rotateDelayMs;

    private final SwappableDataSource swappable = new SwappableDataSource();
    private volatile HikariDataSource currentPool;

    // Usa il VaultTemplate configurato da Spring Cloud Vault (AppRole in Compose).
    private final VaultTemplate vault;

    public VaultSwappingDataSourceConfig(VaultTemplate vault) {
        this.vault = vault;
    }

    @Bean
    @Primary
    public DataSource dataSource() {
        // JPA/Hibernate vedono sempre lo stesso bean DataSource
        return swappable;
    }

    @PostConstruct
    public void init() {
        log.info("DB ROTATION: init path={} rotateDelayMs={}", dbCredsPath, rotateDelayMs);

        // Primo pool subito allo startup
        swapNow("STARTUP");
    }

//    @Scheduled(fixedDelayString = "${app.db.rotateDelayMs:120000}")
    @Scheduled(
            initialDelayString = "${app.db.rotateDelayMs:39600000}",
            fixedDelayString   = "${app.db.rotateDelayMs:39600000}"
    )
    public void scheduledSwap() {
        swapNow("SWAP");
    }

    private void swapNow(String reason) {
        try {
            VaultResponse resp = vault.read(dbCredsPath);
            if (resp == null || resp.getData() == null) {
                throw new IllegalStateException("Vault response is null for path " + dbCredsPath);
            }

            Map<String, Object> data = resp.getData();
            String username = String.valueOf(data.get("username"));
            String password = String.valueOf(data.get("password")); // NON loggare mai

            HikariDataSource newPool = buildPool(jdbcUrl, username, password, rotateDelayMs);

            // Swap: da qui in poi le nuove connessioni vanno al pool nuovo
            swappable.setDelegate(newPool);

            // Chiudi il vecchio pool dopo lo swap
            HikariDataSource old = currentPool;
            currentPool = newPool;
            if (old != null) old.close();

            log.info("DB {} OK -> user={}, leaseId={}, nextSwapAt={}",
                    reason,
                    safeUser(username),
                    safeLease(resp.getLeaseId()),
                    Instant.now().plusMillis(rotateDelayMs));

        } catch (Exception e) {
            log.error("DB {} FAILED -> {}", reason, e.toString(), e);
        }
    }

    private static HikariDataSource buildPool(String jdbcUrl, String username, String password, long rotateDelayMs) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(jdbcUrl);
        cfg.setUsername(username);
        cfg.setPassword(password);

        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(1);
        cfg.setConnectionTimeout(Duration.ofSeconds(10).toMillis());
        cfg.setValidationTimeout(Duration.ofSeconds(5).toMillis());

        // Connessioni non troppo vecchie rispetto allo swap
        long maxLifetime = Math.max(60_000, rotateDelayMs - 30_000);
        cfg.setMaxLifetime(maxLifetime);

        return new HikariDataSource(cfg);
    }

    private static String safeUser(String username) {
        if (username == null) return "<null>";
        if (username.length() <= 12) return username;
        return username.substring(0, 10) + "..." + username.substring(username.length() - 4);
    }

    private static String safeLease(String leaseId) {
        if (leaseId == null) return "<null>";
        if (leaseId.length() <= 12) return leaseId;
        return leaseId.substring(0, 10) + "...";
    }
}
