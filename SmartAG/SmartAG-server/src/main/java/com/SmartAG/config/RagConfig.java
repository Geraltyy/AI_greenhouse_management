package com.SmartAG.config;

import com.SmartAG.properties.RagProperties;
import com.SmartAG.mapper.rag.RagKnowledgeMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.mapper.MapperFactoryBean;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;
import java.time.Duration;

@Configuration
public class RagConfig {

    @Bean("ragDataSource")
    public DataSource ragDataSource(RagProperties ragProperties) {
        return DataSourceBuilder.create()
                .url(ragProperties.getDbUrl())
                .username(ragProperties.getDbUsername())
                .password(ragProperties.getDbPassword())
                .driverClassName("org.postgresql.Driver")
                .build();
    }

    @Bean("ragSqlSessionFactory")
    public SqlSessionFactory ragSqlSessionFactory(@Qualifier("ragDataSource") DataSource ragDataSource) throws Exception {
        SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
        factoryBean.setDataSource(ragDataSource);
        factoryBean.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/rag/*.xml")
        );
        org.apache.ibatis.session.Configuration configuration = new org.apache.ibatis.session.Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        factoryBean.setConfiguration(configuration);
        return factoryBean.getObject();
    }

    @Bean("ragSqlSessionTemplate")
    public SqlSessionTemplate ragSqlSessionTemplate(@Qualifier("ragSqlSessionFactory") SqlSessionFactory ragSqlSessionFactory) {
        return new SqlSessionTemplate(ragSqlSessionFactory);
    }

    @Bean
    public MapperFactoryBean<RagKnowledgeMapper> ragKnowledgeMapper(
            @Qualifier("ragSqlSessionFactory") SqlSessionFactory ragSqlSessionFactory) {
        MapperFactoryBean<RagKnowledgeMapper> factoryBean = new MapperFactoryBean<>(RagKnowledgeMapper.class);
        factoryBean.setSqlSessionFactory(ragSqlSessionFactory);
        return factoryBean;
    }

    @Bean("ragRestTemplate")
    public RestTemplate ragRestTemplate(RestTemplateBuilder restTemplateBuilder, RagProperties ragProperties) {
        Duration timeout = Duration.ofSeconds(Math.max(ragProperties.getRequestTimeoutSeconds(), 5));
        return restTemplateBuilder
                .setConnectTimeout(timeout)
                .setReadTimeout(timeout)
                .build();
    }
}
