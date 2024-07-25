package com.streamsets.datacollector.runner.explorer.tabular;

import cz.jirutka.rsql.parser.ast.ComparisonNode;
import cz.jirutka.rsql.parser.ast.LogicalNode;
import cz.jirutka.rsql.parser.ast.LogicalOperator;
import cz.jirutka.rsql.parser.ast.Node;
import java.util.List;
import java.util.Objects;
import org.jooq.Condition;
import java.util.stream.Collectors;

public abstract class RsqlSpecBuilder {
   public Condition createCondition(Node node) {
      if (node instanceof LogicalNode) {
         return this.createCondition((LogicalNode)node);
      } else {
         return node instanceof ComparisonNode ? this.createCondition((ComparisonNode)node) : null;
      }
   }

   public Condition createCondition(LogicalNode logicalNode) {
      List<Condition> specs = (List)logicalNode.getChildren().stream().map((node) -> {
         return this.createCondition(node);
      }).filter(Objects::nonNull).collect(Collectors.toList());
      Condition result = specs.get(0);
      int i;
      if (logicalNode.getOperator() == LogicalOperator.AND) {
         for(i = 1; i < specs.size(); ++i) {
            result = this.and(result, specs.get(i));
         }
      } else if (logicalNode.getOperator() == LogicalOperator.OR) {
         for(i = 1; i < specs.size(); ++i) {
            result = this.or(result, specs.get(i));
         }
      }

      return result;
   }

   protected abstract Condition and(Condition var1, Condition var2);

   protected abstract Condition or(Condition var1, Condition var2);

   public abstract Condition createCondition(ComparisonNode var1);
}
