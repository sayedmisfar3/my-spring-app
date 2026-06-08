package com.clinic.config;

import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;

public class CustomPhysicalNamingStrategy extends CamelCaseToUnderscoresNamingStrategy {

    @Override
    public Identifier toPhysicalColumnName(Identifier name, JdbcEnvironment jdbcEnvironment) {
        // If the Java field or column annotation is explicitly 'chargeId', preserve its case!
        if (name != null && "chargeId".equals(name.getText())) {
            return name;
        }
        // For everything else, convert camelCase to snake_case automatically
        return super.toPhysicalColumnName(name, jdbcEnvironment);
    }
}