package com.macro.mall.sdc.e4;

import com.macro.mall.dao.OmsOrderReturnApplyDao;
import com.macro.mall.dto.OmsOrderReturnApplyResult;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * E4-00 课堂主例（一）：在 H2 MYSQL 兼容模式下加载真实 OmsOrderReturnApplyDao.xml，
 * 覆盖课件演示的四组场景，验证 @Param("id") 与 columnPrefix="ca_" 关联映射。
 */
class SDCE400MappingTest {
    private static SqlSessionFactory factory;

    @BeforeAll
    static void initH2Schema() throws Exception {
        DataSource ds = new UnpooledDataSource("org.h2.Driver",
                "jdbc:h2:mem:sdc_e4_return_apply;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE oms_order_return_apply (id BIGINT PRIMARY KEY, company_address_id BIGINT, return_name VARCHAR(80))");
            s.execute("CREATE TABLE oms_company_address (id BIGINT PRIMARY KEY, address_name VARCHAR(80), name VARCHAR(80), phone VARCHAR(80), province VARCHAR(80), city VARCHAR(80), region VARCHAR(80), detail_address VARCHAR(80))");
            s.execute("INSERT INTO oms_company_address (id,address_name,name,city) VALUES (3,'杭州仓','Alice','Hangzhou'), (4,'苏州仓','Bob','Suzhou')");
            s.execute("INSERT INTO oms_order_return_apply VALUES (201,3,'Customer A'), (202,NULL,'No address'), (203,4,'Customer B')");
        }
        Configuration config = new Configuration(new Environment("e4-orm", new JdbcTransactionFactory(), ds));
        for (String resource : new String[]{
                "com/macro/mall/mapper/OmsOrderReturnApplyMapper.xml",
                "com/macro/mall/mapper/OmsCompanyAddressMapper.xml",
                "dao/OmsOrderReturnApplyDao.xml"}) {
            try (InputStream input = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(input, config, resource, config.getSqlFragments()).parse();
            }
        }
        factory = new SqlSessionFactoryBuilder().build(config);
    }

    @AfterAll
    static void tearDown() {
        factory = null;
    }

    @Test
    void mapsFirstCompanyAddressWithoutConfusingIds() {
        try (SqlSession session = factory.openSession()) {
            OmsOrderReturnApplyResult res = session.getMapper(OmsOrderReturnApplyDao.class).getDetail(201L);
            assertNotNull(res);
            assertEquals(201L, res.getId());
            assertEquals("Customer A", res.getReturnName());
            assertNotNull(res.getCompanyAddress());
            assertEquals(3L, res.getCompanyAddress().getId());
            assertEquals("杭州仓", res.getCompanyAddress().getAddressName());
            assertEquals("Hangzhou", res.getCompanyAddress().getCity());
        }
    }

    @Test
    void mapsSecondCompanyAddressIndependently() {
        try (SqlSession session = factory.openSession()) {
            OmsOrderReturnApplyResult res = session.getMapper(OmsOrderReturnApplyDao.class).getDetail(203L);
            assertNotNull(res);
            assertEquals(203L, res.getId());
            assertNotNull(res.getCompanyAddress());
            assertEquals(4L, res.getCompanyAddress().getId());
            assertEquals("苏州仓", res.getCompanyAddress().getAddressName());
            assertEquals("Suzhou", res.getCompanyAddress().getCity());
        }
    }

    @Test
    void leavesCompanyAddressNullWhenForeignKeyIsNull() {
        try (SqlSession session = factory.openSession()) {
            OmsOrderReturnApplyResult res = session.getMapper(OmsOrderReturnApplyDao.class).getDetail(202L);
            assertNotNull(res);
            assertEquals(202L, res.getId());
            assertNull(res.getCompanyAddress());
        }
    }

    @Test
    void returnsNullWhenReturnApplyDoesNotExist() {
        try (SqlSession session = factory.openSession()) {
            assertNull(session.getMapper(OmsOrderReturnApplyDao.class).getDetail(999L));
        }
    }
}
