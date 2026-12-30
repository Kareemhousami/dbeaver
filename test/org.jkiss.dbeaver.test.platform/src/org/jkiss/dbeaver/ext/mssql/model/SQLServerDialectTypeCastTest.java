/*
 * DBeaver - Universal Database Manager
 * Copyright (C) 2010-2026 DBeaver Corp and others
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jkiss.dbeaver.ext.mssql.model;

import org.jkiss.code.NotNull;
import org.jkiss.dbeaver.model.DBPDataSource;
import org.jkiss.dbeaver.model.data.DBDAttributeConstraint;
import org.jkiss.dbeaver.model.exec.DBCLogicalOperator;
import org.jkiss.dbeaver.model.struct.DBSAttributeBase;
import org.jkiss.junit.DBeaverUnitTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.sql.Timestamp;

public class SQLServerDialectTypeCastTest extends DBeaverUnitTest {

    private final SQLServerDialectMssql dialect = new SQLServerDialectMssql();

    @ParameterizedTest
    @ValueSource(strings = {"datetime", "DATETIME"})
    public void convertsDatetimeParameterInCondition(@NotNull String typeName) {
        Assertions.assertEquals("CAST(? AS datetime)", dialect.getTypeCastClause(column(typeName), "?", true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"datetime2", "smalldatetime", "datetimeoffset", "date", "time", "timestamp", "int", "nvarchar"})
    public void keepsParametersOfOtherTypes(@NotNull String typeName) {
        Assertions.assertEquals("?", dialect.getTypeCastClause(column(typeName), "?", true));
    }

    @Test
    public void keepsColumnsLiteralsAndAssignedValues() {
        DBSAttributeBase column = column("datetime");
        Assertions.assertEquals("[dt]", dialect.getTypeCastClause(column, "[dt]", true, true));
        Assertions.assertEquals(
            "'2026-02-25 16:09:10.073'",
            dialect.getTypeCastClause(column, "'2026-02-25 16:09:10.073'", true)
        );
        Assertions.assertEquals("?", dialect.getTypeCastClause(column, "?", false));
    }

    @Test
    public void convertsEveryDatetimeParameterOfInFilter() {
        DBPDataSource dataSource = Mockito.mock(DBPDataSource.class);
        Mockito.when(dataSource.getSQLDialect()).thenReturn(dialect);
        DBDAttributeConstraint constraint = new DBDAttributeConstraint(column("datetime"), 0);
        constraint.setOperator(DBCLogicalOperator.IN);
        constraint.setValue(new Object[]{
            Timestamp.valueOf("2026-02-25 16:09:10.073"),
            Timestamp.valueOf("2026-02-25 15:32:07.52")
        });

        String condition = dialect.getQueryGenerator().getConstraintCondition(dataSource, constraint, null, false);

        Assertions.assertEquals("IN (CAST(? AS datetime),CAST(? AS datetime))", condition);
    }

    @Test
    public void keepsSybaseParameters() {
        Assertions.assertEquals("?", new SQLServerDialectSybase().getTypeCastClause(column("datetime"), "?", true));
    }

    @NotNull
    private static DBSAttributeBase column(@NotNull String typeName) {
        DBSAttributeBase column = Mockito.mock(DBSAttributeBase.class);
        Mockito.when(column.getTypeName()).thenReturn(typeName);
        return column;
    }
}
