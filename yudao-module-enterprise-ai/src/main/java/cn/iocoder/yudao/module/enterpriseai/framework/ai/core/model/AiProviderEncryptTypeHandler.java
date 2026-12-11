package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.model;

import cn.iocoder.yudao.framework.mybatis.core.type.EncryptTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.io.StringReader;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Same framework ciphertext/key configuration; avoid exposing ciphertext as a logged JDBC string parameter. */
public class AiProviderEncryptTypeHandler extends EncryptTypeHandler {
    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        String encrypted = encrypt(parameter);
        ps.setCharacterStream(i, new StringReader(encrypted), encrypted.length());
    }
}
