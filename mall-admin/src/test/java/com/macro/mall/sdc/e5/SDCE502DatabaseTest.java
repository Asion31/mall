package com.macro.mall.sdc.e5;

import com.macro.mall.mapper.PmsProductAttributeCategoryMapper;
import com.macro.mall.mapper.PmsProductAttributeMapper;
import com.macro.mall.model.PmsProductAttribute;
import com.macro.mall.model.PmsProductAttributeCategory;
import com.macro.mall.model.PmsProductAttributeExample;
import com.macro.mall.service.impl.PmsProductAttributeServiceImpl;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class SDCE502DatabaseTest {


    @Test
    void allMissingIdsOnMysqlLeaveCountsUnchanged() throws Exception {
        Mysql mysql = Mysql.openOrAbort();
        try {
            long categoryId = mysql.insertCategory();
            long attributeId = mysql.insertAttribute(categoryId);
            Counts beforeCounts = mysql.readCounts(categoryId);
            AttributeRow beforeAttribute = mysql.readAttribute(attributeId);
            List<Long> missing = mysql.absentIds();
            PmsProductAttributeServiceImpl real = new PmsProductAttributeServiceImpl();
            ReflectionTestUtils.setField(real, "productAttributeMapper", mysql.attributeMapper);
            ReflectionTestUtils.setField(real, "productAttributeCategoryMapper", mysql.categoryMapper);
            assertEquals(0, org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> real.delete(missing)));
            assertEquals(beforeCounts, mysql.readCounts(categoryId));
            assertEquals(beforeAttribute, mysql.readAttribute(attributeId));
        } finally {
            mysql.cleanup();
        }
    }


    private record Counts(int attributeCount, int paramCount) {
    }

    private record AttributeRow(long categoryId, int type, String name) {
    }

    private static final class Mysql {
        private final DataSource dataSource;
        private final PmsProductAttributeMapper attributeMapper;
        private final PmsProductAttributeCategoryMapper categoryMapper;
        private Long categoryId;
        private Long attributeId;

        private Mysql(DataSource dataSource, PmsProductAttributeMapper attributeMapper,
                      PmsProductAttributeCategoryMapper categoryMapper) {
            this.dataSource = dataSource;
            this.attributeMapper = attributeMapper;
            this.categoryMapper = categoryMapper;
        }

        private static Mysql openOrAbort() throws Exception {
            Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
            Path yml = null;
            for (int i = 0; i < 5 && dir != null; i++) {
                Path candidate = dir.resolve("SDC/environment/application-sdc.yml");
                if (Files.isRegularFile(candidate)) {
                    yml = candidate;
                    break;
                }
                dir = dir.getParent();
            }
            assumeTrue(yml != null, "阻塞: 找不到 application-sdc.yml，真实库删除未执行");
            YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
            yaml.setResources(new FileSystemResource(yml));
            Properties properties = yaml.getObject();
            String url = properties.getProperty("spring.datasource.url").replace("://localhost:", "://127.0.0.1:");
            assumeTrue(url.contains("127.0.0.1:13306"), "阻塞: 数据源不是 127.0.0.1:13306，真实库删除未执行");
            if (!url.contains("connectTimeout=")) {
                url = url + "&connectTimeout=3000&socketTimeout=15000";
            }
            DriverManagerDataSource dataSource = new DriverManagerDataSource(
                    url, properties.getProperty("spring.datasource.username"), properties.getProperty("spring.datasource.password"));
            dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
            SQLException failure = null;
            boolean connected = false;
            try (Connection connection = dataSource.getConnection()) {
                connected = connection.isValid(2);
            } catch (SQLException ex) {
                failure = ex;
            }
            assumeTrue(connected, "阻塞: MySQL 127.0.0.1:13306 不可连接，全不存在 ID 的真实删除未执行"
                    + (failure == null ? "" : ": " + failure.getMessage()));
            SqlSessionFactoryBean factoryBean = new SqlSessionFactoryBean();
            factoryBean.setDataSource(dataSource);
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] attributeXml = resolver.getResources("classpath*:com/macro/mall/mapper/PmsProductAttributeMapper.xml");
            Resource[] categoryXml = resolver.getResources("classpath*:com/macro/mall/mapper/PmsProductAttributeCategoryMapper.xml");
            factoryBean.setMapperLocations(attributeXml[0], categoryXml[0]);
            factoryBean.afterPropertiesSet();
            SqlSessionFactory factory = factoryBean.getObject();
            SqlSessionTemplate session = new SqlSessionTemplate(factory);
            return new Mysql(dataSource, session.getMapper(PmsProductAttributeMapper.class),
                    session.getMapper(PmsProductAttributeCategoryMapper.class));
        }

        private long insertCategory() {
            PmsProductAttributeCategory category = new PmsProductAttributeCategory();
            category.setName("sdc-e303-" + UUID.randomUUID().toString().substring(0, 8));
            category.setAttributeCount(3);
            category.setParamCount(4);
            categoryMapper.insertSelective(category);
            categoryId = category.getId();
            return categoryId;
        }

        private long insertAttribute(long ownerId) {
            PmsProductAttribute attribute = new PmsProductAttribute();
            attribute.setProductAttributeCategoryId(ownerId);
            attribute.setName("sdc-e303-x-" + UUID.randomUUID().toString().substring(0, 8));
            attribute.setType(0);
            attributeMapper.insertSelective(attribute);
            attributeId = attribute.getId();
            return attributeId;
        }

        private List<Long> absentIds() throws SQLException {
            if (count(999L) == 0) {
                return List.of(999L, 999L);
            }
            long fallback = 9_000_000_000_999L;
            if (count(fallback) != 0) {
                throw new IllegalStateException("no absent attribute id");
            }
            return List.of(fallback, fallback);
        }

        private long count(long id) throws SQLException {
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "select count(*) from pms_product_attribute where id = ?")) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        }

        private Counts readCounts(long id) throws SQLException {
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "select attribute_count, param_count from pms_product_attribute_category where id = ?")) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("category " + id + " not visible");
                    }
                    return new Counts(rs.getInt(1), rs.getInt(2));
                }
            }
        }

        private AttributeRow readAttribute(long id) throws SQLException {
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "select product_attribute_category_id, type, name from pms_product_attribute where id = ?")) {
                statement.setLong(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException("attribute " + id + " not visible");
                    }
                    return new AttributeRow(rs.getLong(1), rs.getInt(2), rs.getString(3));
                }
            }
        }

        private void cleanup() {
            try (Connection connection = dataSource.getConnection()) {
                connection.setAutoCommit(true);
                deleteById(connection, "delete from pms_product_attribute where id = ?", attributeId);
                deleteById(connection, "delete from pms_product_attribute_category where id = ?", categoryId);
            } catch (SQLException ex) {
                throw new IllegalStateException("cleanup failed for attribute=" + attributeId + " category=" + categoryId, ex);
            }
        }

        private static void deleteById(Connection connection, String sql, Long id) throws SQLException {
            if (id == null) {
                return;
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, id);
                statement.executeUpdate();
            }
        }
    }
}
