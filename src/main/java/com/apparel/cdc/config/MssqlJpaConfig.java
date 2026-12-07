package com.apparel.cdc.config;

import lombok.val;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

import javax.sql.DataSource;
import java.util.Map;

@Configuration
@EnableJpaRepositories(
        basePackages = "com.apparel.cdc.mssql.repository",
        entityManagerFactoryRef = "mssqlEntityManagerFactory"
)
public class MssqlJpaConfig {

    @Bean(name = "mssqlDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.mssql")
    public DataSource mssqlDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Bean(name = "mssqlEntityManagerFactory")
    public LocalContainerEntityManagerFactoryBean mssqlEntityManagerFactory(
            @Qualifier("mssqlDataSource") final DataSource dataSource) {
        val entityManagerFactoryBean = new LocalContainerEntityManagerFactoryBean();
        entityManagerFactoryBean.setDataSource(dataSource);
        entityManagerFactoryBean.setPackagesToScan("com.apparel.cdc.mssql.model");
        entityManagerFactoryBean.setPersistenceUnitName("mssql");
        
        val vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setDatabasePlatform("org.hibernate.dialect.SQLServerDialect");
        vendorAdapter.setShowSql(false);
        entityManagerFactoryBean.setJpaVendorAdapter(vendorAdapter);
        
        val properties = Map.of("hibernate.hbm2ddl.auto", "none", "hibernate.format_sql", "true");
        entityManagerFactoryBean.setJpaPropertyMap(properties);
        
        return entityManagerFactoryBean;
    }
}
