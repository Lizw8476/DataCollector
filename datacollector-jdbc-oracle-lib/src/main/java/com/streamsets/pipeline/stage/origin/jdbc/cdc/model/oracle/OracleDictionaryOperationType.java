package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import java.util.Optional;
import java.util.regex.Pattern;

public enum OracleDictionaryOperationType {
   CREATE_TABLE("(?si).*CREATE\\s+TABLE\\s+.+", "create table"),
   ALTER_TABLE("(?si).*ALTER\\s+TABLE\\s+.+", "alter table"),
   DROP_TABLE("(?si).*DROP\\s+TABLE\\s+.+", "drop table"),
   TRUNCATE_TABLE("(?si).*TRUNCATE\\s+TABLE\\s+.+", "truncate table");

   public final String clause;
   public final String statement;
   private final Pattern pattern;

   private OracleDictionaryOperationType(String clause, String statement) {
      this.clause = clause;
      this.statement = statement;
      this.pattern = Pattern.compile(clause);
   }

   public boolean accepts(String statement) {
      return this.pattern.matcher(statement).matches();
   }

   public static Optional match(String statement) {
      Optional optional = Optional.empty();
      OracleDictionaryOperationType[] var2 = values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         OracleDictionaryOperationType operation = var2[var4];
         if (operation.accepts(statement)) {
            optional = Optional.of(operation);
            break;
         }
      }

      return optional;
   }

   // $FF: synthetic method
   private static OracleDictionaryOperationType[] $values() {
      return new OracleDictionaryOperationType[]{CREATE_TABLE, ALTER_TABLE, DROP_TABLE, TRUNCATE_TABLE};
   }
}
