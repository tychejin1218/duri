package com.duri.config;

import com.duri.common.constants.Constants;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import javax.sql.DataSource;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.flyway.autoconfigure.FlywayDataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.boot.jpa.EntityManagerFactoryBuilder;
import org.springframework.boot.jpa.autoconfigure.JpaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 메인 데이터 소스 설정
 *
 * <p>Writer/Reader 분리 라우팅, JPA, QueryDSL 통합 설정
 * {@code @Transactional(readOnly = true)} 여부에 따라 자동으로 데이터 소스 라우팅
 *
 * <p>JPA Auditing 은 {@link com.duri.DuriApplication} 의 {@code @EnableJpaAuditing} 에서만 활성화
 */
@AllArgsConstructor
@EnableTransactionManagement
@EnableJpaRepositories(
    basePackages = MainDataSourceConfig.JPA_REPOSITORY_PACKAGES,
    entityManagerFactoryRef = MainDataSourceConfig.ENTITY_MANAGER_FACTORY,
    transactionManagerRef = MainDataSourceConfig.TX_MANAGER
)
@Configuration
public class MainDataSourceConfig {

  public static final String DATASOURCE_PREFIX = "main";
  private static final String DATASOURCE_PROPERTY_PREFIX = "main.datasource";

  private static final String DATASOURCE_BEAN_NAME = "DataSource";

  public static final String WRITER_DATASOURCE_BEAN = DATASOURCE_PREFIX + "WriterDataSource";
  public static final String READER_DATASOURCE_BEAN = DATASOURCE_PREFIX + "ReaderDataSource";
  public static final String ROUTING_DATASOURCE = DATASOURCE_PREFIX + DATASOURCE_BEAN_NAME;

  public static final String ENTITY_MANAGER_FACTORY = DATASOURCE_PREFIX + "EntityManagerFactory";
  public static final String TX_MANAGER = DATASOURCE_PREFIX + "TransactionManager";

  private static final String[] JPA_ENTITY_PACKAGES = {Constants.BASE_PACKAGE + ".**.entity"};
  public static final String JPA_REPOSITORY_PACKAGES = Constants.BASE_PACKAGE + ".**.repository";

  /**
   * 데이터 소스 속성 설정
   *
   * @param url Writer JDBC URL
   * @return 설정된 {@link DataSourceProperties} 객체
   */
  @Primary
  @ConfigurationProperties(prefix = DATASOURCE_PROPERTY_PREFIX)
  @Bean
  public DataSourceProperties dataSourceProperties(
      @Value("${" + DATASOURCE_PROPERTY_PREFIX + ".writer-jdbc-url}") String url) {
    DataSourceProperties dataSourceProperties = new DataSourceProperties();
    dataSourceProperties.setUrl(url);
    return dataSourceProperties;
  }

  /**
   * Writer 데이터 소스 설정
   *
   * <p>Flyway 마이그레이션은 항상 Writer 로 실행한다 ({@link FlywayDataSource}).
   *
   * @param dataSourceProperties 데이터 소스 속성
   * @return HikariCP 기반의 Writer {@link DataSource}
   */
  // 보일러플레이트는 Writer 에도 @Primary 를 두지만, 라우팅 데이터 소스와 @Primary 가 겹치면
  // DataSource 하나를 주입받는 자동 설정(Flyway 등)이 실패하므로 @Primary 는 라우팅에만 둔다
  @FlywayDataSource
  @ConfigurationProperties(prefix = DATASOURCE_PROPERTY_PREFIX + ".hikari")
  @Bean(name = WRITER_DATASOURCE_BEAN)
  public DataSource writerDataSource(DataSourceProperties dataSourceProperties) {
    return dataSourceProperties
        .initializeDataSourceBuilder()
        .type(HikariDataSource.class)
        .build();
  }

  /**
   * Reader 데이터 소스 설정
   *
   * <p>Writer 데이터 소스의 HikariCP 설정을 상속받아 URL만 변경
   *
   * @param url        Reader JDBC URL
   * @param dataSource Writer 데이터 소스
   * @return Reader {@link DataSource}
   */
  @Bean(READER_DATASOURCE_BEAN)
  public DataSource readDataSource(
      @Value("${" + DATASOURCE_PROPERTY_PREFIX + ".reader-jdbc-url}") String url,
      @Qualifier(DATASOURCE_PREFIX + "WriterDataSource") DataSource dataSource) {
    return DataSourceBuilder.derivedFrom(dataSource).url(url).build();
  }

  /**
   * Read/Write 라우팅 데이터 소스 설정
   *
   * <p>{@code @Transactional(readOnly = true)} 여부에 따라 자동 라우팅
   *
   * @param writerDataSource Writer 데이터 소스
   * @param readDataSource   Reader 데이터 소스
   * @return 라우팅 {@link DataSource}
   */
  @Primary
  @Bean(name = ROUTING_DATASOURCE)
  public DataSource dataSource(
      @Qualifier(WRITER_DATASOURCE_BEAN) DataSource writerDataSource,
      @Qualifier(READER_DATASOURCE_BEAN) DataSource readDataSource) {
    LazyConnectionDataSourceProxy proxy = new LazyConnectionDataSourceProxy(writerDataSource);
    proxy.setReadOnlyDataSource(readDataSource);
    return proxy;
  }

  /**
   * JPA 속성 설정
   *
   * @return 설정된 {@link JpaProperties} 객체
   */
  @Primary
  @Bean(DATASOURCE_PREFIX + "JpaProperties")
  @ConfigurationProperties(prefix = DATASOURCE_PREFIX + ".jpa")
  public JpaProperties jpaProperties() {
    return new JpaProperties();
  }

  /**
   * JPA 엔티티 매니저 팩토리 설정
   *
   * @param dataSource    데이터 소스
   * @param jpaProperties JPA 관련 속성
   * @return 설정된 {@link LocalContainerEntityManagerFactoryBean}
   */
  @Primary
  @Bean(name = ENTITY_MANAGER_FACTORY)
  public LocalContainerEntityManagerFactoryBean entityManagerFactory(
      @Qualifier(DATASOURCE_PREFIX + DATASOURCE_BEAN_NAME) DataSource dataSource,
      @Qualifier(DATASOURCE_PREFIX + "JpaProperties") JpaProperties jpaProperties) {
    return this.entityManagerFactoryBuilder(jpaProperties)
        .dataSource(dataSource)
        .packages(JPA_ENTITY_PACKAGES)
        .properties(jpaProperties.getProperties())
        .persistenceUnit(DATASOURCE_PREFIX + "EntityManager")
        .build();
  }

  /**
   * 엔티티 매니저 팩토리 빌더 설정
   *
   * @param jpaProperties JPA 관련 속성 객체
   * @return 설정된 {@link EntityManagerFactoryBuilder}
   */
  private EntityManagerFactoryBuilder entityManagerFactoryBuilder(JpaProperties jpaProperties) {
    HibernateJpaVendorAdapter jpaVendorAdapter = new HibernateJpaVendorAdapter();
    jpaVendorAdapter.setGenerateDdl(jpaProperties.isGenerateDdl());
    jpaVendorAdapter.setShowSql(jpaProperties.isShowSql());
    jpaVendorAdapter.setDatabasePlatform(jpaProperties.getDatabasePlatform());
    return new EntityManagerFactoryBuilder(
        jpaVendorAdapter,
        dataSource -> jpaProperties.getProperties(),
        null
    );
  }

  /**
   * 트랜잭션 매니저 설정
   *
   * @param entityManagerFactory JPA 엔티티 매니저 팩토리
   * @return JPA 기반의 {@link PlatformTransactionManager}
   */
  @Primary
  @Bean(name = TX_MANAGER)
  public PlatformTransactionManager transactionManager(
      @Qualifier(ENTITY_MANAGER_FACTORY)
      LocalContainerEntityManagerFactoryBean entityManagerFactory) {
    JpaTransactionManager jpaTransactionManager = new JpaTransactionManager();
    jpaTransactionManager.setEntityManagerFactory(entityManagerFactory.getObject());
    return jpaTransactionManager;
  }

  /**
   * JPA 및 QueryDSL 설정을 위한 내부 클래스
   */
  @Configuration
  class QuerydslConfig {

    @PersistenceContext(unitName = DATASOURCE_PREFIX + "EntityManager")
    private EntityManager mainEntityManager;

    /**
     * JPAQueryFactory 빈 설정
     *
     * @return {@link JPAQueryFactory} 객체
     */
    @Bean
    public JPAQueryFactory mainJpaQueryFactory() {
      return new JPAQueryFactory(mainEntityManager);
    }
  }
}
