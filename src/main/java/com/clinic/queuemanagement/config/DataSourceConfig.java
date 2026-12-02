package com.clinic.queuemanagement.config;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.flyway.FlywayDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.orm.jpa.EntityManagerFactoryBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

/**
 * Configures six least-privilege MySQL connection pools so database isolation is
 * enforced by MySQL grants rather than application code alone.
 */
@Configuration
@ConditionalOnProperty(name = "app.db.enabled", havingValue = "true", matchIfMissing = true)
@EnableTransactionManagement
@EnableJpaRepositories(
        basePackages = "com.clinic.queuemanagement.repository",
        entityManagerFactoryRef = "entityManagerFactory",
        transactionManagerRef = "transactionManager"
)
public class DataSourceConfig {

    @Bean(name = "migrationDataSource")
    @FlywayDataSource
    @ConfigurationProperties(prefix = "app.datasource.migration")
    public DataSource migrationDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "migrationJdbcTemplate")
    public JdbcTemplate migrationJdbcTemplate(@Qualifier("migrationDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "migrationTransactionManager")
    public PlatformTransactionManager migrationTransactionManager(
            @Qualifier("migrationDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Primary
    @Bean(name = "frontDeskDataSource")
    @ConfigurationProperties(prefix = "app.datasource.front-desk")
    public DataSource frontDeskDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Primary
    @Bean(name = "entityManagerFactory")
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            EntityManagerFactoryBuilder builder,
            @Qualifier("frontDeskDataSource") DataSource frontDeskDataSource) {
        return builder
                .dataSource(frontDeskDataSource)
                .packages("com.clinic.queuemanagement.entity")
                .persistenceUnit("frontDesk")
                .build();
    }

    @Primary
    @Bean(name = "transactionManager")
    public PlatformTransactionManager transactionManager(
            @Qualifier("entityManagerFactory") EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }

    @Bean(name = "frontDeskJdbcTemplate")
    public JdbcTemplate frontDeskJdbcTemplate(@Qualifier("frontDeskDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "authDataSource")
    @ConfigurationProperties(prefix = "app.datasource.auth")
    public DataSource authDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "authJdbcTemplate")
    public JdbcTemplate authJdbcTemplate(@Qualifier("authDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "publicDataSource")
    @ConfigurationProperties(prefix = "app.datasource.public-display")
    public DataSource publicDataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "publicJdbcTemplate")
    public JdbcTemplate publicJdbcTemplate(@Qualifier("publicDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "doctor1DataSource")
    @ConfigurationProperties(prefix = "app.datasource.doctor1")
    public DataSource doctor1DataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "doctor1JdbcTemplate")
    public JdbcTemplate doctor1JdbcTemplate(@Qualifier("doctor1DataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "doctor1TransactionManager")
    public PlatformTransactionManager doctor1TransactionManager(
            @Qualifier("doctor1DataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean(name = "doctor2DataSource")
    @ConfigurationProperties(prefix = "app.datasource.doctor2")
    public DataSource doctor2DataSource() {
        return DataSourceBuilder.create().type(HikariDataSource.class).build();
    }

    @Bean(name = "doctor2JdbcTemplate")
    public JdbcTemplate doctor2JdbcTemplate(@Qualifier("doctor2DataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "doctor2TransactionManager")
    public PlatformTransactionManager doctor2TransactionManager(
            @Qualifier("doctor2DataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
