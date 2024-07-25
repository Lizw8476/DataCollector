package com.streamsets.datacollector.runner.explorer.tabular;

import cz.jirutka.rsql.parser.ast.ComparisonOperator;
import java.util.List;
import org.jooq.Condition;
import org.jooq.impl.DSL;

public class RsqlCondition {
   private String table;
   private String column;
   private ComparisonOperator operator;
   private List arguments;

   public RsqlCondition(String table, String column, ComparisonOperator operator, List arguments) {
      this.table = table;
      this.column = column;
      this.operator = operator;
      this.arguments = arguments;
   }

   public Condition toPredicate() {
      return this.toPredicateBasic(String.class);
   }

   private Condition toPredicateBasic(Class type) {
      Object argument = this.arguments.get(0);
      switch (RsqlSearchOperation.getSimpleOperator(this.operator)) {
         case EQUAL:
            if (argument != null) {
               return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).like(argument.toString().replace('*', '%'))});
            }

            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).isNull()});
         case NOT_EQUAL:
            if (argument != null) {
               return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).notLike(argument.toString().replace('*', '%'))});
            }

            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).isNotNull()});
         case GREATER_THAN:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).greaterThan(argument)});
         case GREATER_THAN_OR_EQUAL:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).greaterOrEqual(argument)});
         case LESS_THAN:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).lessThan(argument)});
         case LESS_THAN_OR_EQUAL:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).lessOrEqual(argument)});
         case IN:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).in(this.arguments)});
         case NOT_IN:
            return DSL.and(new Condition[]{DSL.field(this.table + "." + this.column).notIn(this.arguments)});
         default:
            return null;
      }
   }
}
