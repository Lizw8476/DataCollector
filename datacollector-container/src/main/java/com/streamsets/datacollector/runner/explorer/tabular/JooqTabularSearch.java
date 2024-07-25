package com.streamsets.datacollector.runner.explorer.tabular;

import cz.jirutka.rsql.parser.RSQLParser;
import cz.jirutka.rsql.parser.ast.Node;
import java.sql.Connection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.jooq.*;
import org.jooq.conf.RenderNameCase;
import org.jooq.impl.DSL;
import org.jooq.impl.DefaultConfiguration;

public class JooqTabularSearch {
   private static final Configuration JOOQ_CONFIG;
   private final Set validElements;
   private final String table;
   private final Set columns;

   public JooqTabularSearch(Set validElements, String table, Set columns) {
      this.validElements = validElements;
      this.table = table;
      this.columns = columns;
   }

   SelectForStep toJooq(DSLContext dslContext, List schemaElementsX, Map<String, String> fixedElements, String search, int offset, int len) {
      List selectColumns = ExplorerSchemaSql.toSqlColumnsInterlacingTypeColumns(schemaElementsX);
      String fixedSearch = (String)((Map<String, String>)Optional.ofNullable(fixedElements).orElse(Collections.emptyMap())).entrySet().stream().map((e) -> {
         return (String)e.getKey() + " == '" + (String)e.getValue() + "'";
      }).collect(Collectors.joining(" and "));
      search = search != null && !search.trim().isEmpty() ? search : "";
      if (!fixedSearch.isEmpty()) {
         if (!search.isEmpty()) {
            search = fixedSearch + " and ( " + search + " ) ";
         } else {
            search = fixedSearch;
         }
      }

      Node rootNode = null;
      if (!search.trim().isEmpty()) {
         try {
            rootNode = (new RSQLParser()).parse(search);
         } catch (Exception var14) {
            throw new IllegalArgumentException(String.format("Invalid RSQL '%s': %s", search, var14.getMessage()), var14);
         }
      }

      RsqlVisitor visitor = new RsqlVisitor(this.validElements, this.table, ExplorerSchemaSql::toSqlIdentifier);
      Condition predicate = rootNode == null ? DSL.trueCondition() : (Condition)rootNode.accept(visitor);
      List select = (List)selectColumns.stream().map((e) -> {
         return DSL.field(this.table + "." + e);
      }).collect(Collectors.toList());
      SelectForStep query = dslContext.selectDistinct(select).from(this.table).where((Condition)predicate).orderBy(select).offset(offset).limit(len);
      return query;
   }

   public List search(Connection conn, List schemaElements, Map fixedSchemaElements, String search, int offset, int len) {
      DSLContext dslContext = DSL.using(JOOQ_CONFIG.derive(conn));
      SelectForStep jooq = this.toJooq(dslContext, schemaElements, fixedSchemaElements, search, offset, len);
      Result<Record> result = jooq.fetch();
      return (List)result.stream().map((r) -> {
         return (String[])r.intoList().stream().map((e) -> {
            return e == null ? null : e.toString();
         }).toArray((x$0) -> {
            return new String[x$0];
         });
      }).collect(Collectors.toList());
   }

   static {
      DefaultConfiguration config = new DefaultConfiguration();
      config.settings().withRenderNameCase(RenderNameCase.AS_IS);
      config.setSQLDialect(SQLDialect.H2);
      JOOQ_CONFIG = config;
   }
}
