package com.streamsets.datacollector.runner.explorer.tabular;

import cz.jirutka.rsql.parser.ast.ComparisonNode;
import java.util.function.Function;
import org.jooq.Condition;
import org.jooq.impl.DSL;

public class JooqRsqlSpecBuilder extends RsqlSpecBuilder {
   private final String table;
   private final Function toSqlIdentifier;

   public JooqRsqlSpecBuilder(String table, Function toSqlIdentifier) {
      this.table = table;
      this.toSqlIdentifier = toSqlIdentifier;
   }

   protected Condition and(Condition c1, Condition c2) {
      return DSL.and(c1, c2);
   }

   protected Condition or(Condition c1, Condition c2) {
      return DSL.or(c1, c2);
   }

   public Condition createCondition(ComparisonNode comparisonNode) {
      return (new RsqlCondition(this.table, (String)this.toSqlIdentifier.apply(comparisonNode.getSelector()), comparisonNode.getOperator(), comparisonNode.getArguments())).toPredicate();
   }
}
