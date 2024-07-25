package com.streamsets.datacollector.runner.explorer.tabular;

import cz.jirutka.rsql.parser.ast.ComparisonOperator;
import cz.jirutka.rsql.parser.ast.RSQLOperators;
import java.util.Arrays;

public enum RsqlSearchOperation {
   EQUAL(RSQLOperators.EQUAL),
   NOT_EQUAL(RSQLOperators.NOT_EQUAL),
   GREATER_THAN(RSQLOperators.GREATER_THAN),
   GREATER_THAN_OR_EQUAL(RSQLOperators.GREATER_THAN_OR_EQUAL),
   LESS_THAN(RSQLOperators.LESS_THAN),
   LESS_THAN_OR_EQUAL(RSQLOperators.LESS_THAN_OR_EQUAL),
   IN(RSQLOperators.IN),
   NOT_IN(RSQLOperators.NOT_IN);

   private ComparisonOperator operator;

   private RsqlSearchOperation(ComparisonOperator operator) {
      this.operator = operator;
   }

   public static RsqlSearchOperation getSimpleOperator(ComparisonOperator operator) {
      return (RsqlSearchOperation)Arrays.stream(values()).filter((operation) -> {
         return operation.getOperator() == operator;
      }).findAny().orElse(null);
   }

   public ComparisonOperator getOperator() {
      return this.operator;
   }

   // $FF: synthetic method
   private static RsqlSearchOperation[] $values() {
      return new RsqlSearchOperation[]{EQUAL, NOT_EQUAL, GREATER_THAN, GREATER_THAN_OR_EQUAL, LESS_THAN, LESS_THAN_OR_EQUAL, IN, NOT_IN};
   }
}
