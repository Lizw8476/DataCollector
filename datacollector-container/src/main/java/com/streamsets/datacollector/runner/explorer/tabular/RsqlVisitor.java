package com.streamsets.datacollector.runner.explorer.tabular;

import com.google.common.base.Preconditions;
import cz.jirutka.rsql.parser.ast.AndNode;
import cz.jirutka.rsql.parser.ast.ComparisonNode;
import cz.jirutka.rsql.parser.ast.LogicalNode;
import cz.jirutka.rsql.parser.ast.Node;
import cz.jirutka.rsql.parser.ast.OrNode;
import cz.jirutka.rsql.parser.ast.RSQLVisitor;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Function;
import org.jooq.Condition;

public class RsqlVisitor implements RSQLVisitor<Condition, Void> {
   private final Set validElements;
   private final String table;
   private final RsqlSpecBuilder builder;
   private final Function<String, String> toSqlIdentifier;

   public RsqlVisitor(Set validElements, String table, Function<String, String> toSqlIdentifier) {
      this.validElements = validElements;
      this.table = (String)Preconditions.checkNotNull(table, "columnTableMap");
      this.builder = new JooqRsqlSpecBuilder(table, toSqlIdentifier);
      this.toSqlIdentifier = toSqlIdentifier;
   }

   private void validatePropertyName(ComparisonNode node) {
      if (!this.validElements.contains(node.getSelector())) {
         throw new IllegalArgumentException("TODO");
      }
   }

   private void validateNode(Node node) {
      if (node instanceof LogicalNode) {
         Iterator var2 = ((LogicalNode)node).getChildren().iterator();

         while(var2.hasNext()) {
            Node child = (Node)var2.next();
            if (child instanceof ComparisonNode) {
               this.validatePropertyName((ComparisonNode)child);
            } else if (child instanceof LogicalNode) {
               this.validateNode((LogicalNode)child);
            }
         }
      } else if (node instanceof ComparisonNode) {
         this.validatePropertyName((ComparisonNode)node);
      }

   }

   public Condition visit(AndNode node, Void param) {
      this.validateNode(node);
      return (Condition)this.builder.createCondition((LogicalNode)node);
   }

   public Condition visit(OrNode node, Void param) {
      this.validateNode(node);
      return (Condition)this.builder.createCondition((LogicalNode)node);
   }

   public Condition visit(ComparisonNode node, Void params) {
      this.validateNode(node);
      return (Condition)this.builder.createCondition(node);
   }
}
