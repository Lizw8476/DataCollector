package com.streamsets.pipeline.stage.origin.mysql.filters;

import com.streamsets.pipeline.stage.origin.mysql.EnrichedEvent;
import java.util.regex.Pattern;

public class IncludeTableFilter implements Filter {
   private final Pattern tableName;
   private final Pattern dbName;

   public IncludeTableFilter(String dbAndTable) {
      int i = dbAndTable.indexOf(46);
      if (i == -1) {
         throw new IllegalArgumentException("IncludeTableFilter should have format 'db.tableName'");
      } else {
         String db = dbAndTable.substring(0, i);
         String table = dbAndTable.substring(i + 1, dbAndTable.length());
         this.tableName = Pattern.compile(table.trim().toLowerCase().replaceAll("%", ".*").replace("$", "\\$"));
         this.dbName = Pattern.compile(db.trim().toLowerCase().replaceAll("%", ".*").replace("$", "\\$"));
      }
   }

   public Filter.Result apply(EnrichedEvent event) {
      return this.dbName.matcher(event.getTable().getDatabase().toLowerCase().trim()).matches() && this.tableName.matcher(event.getTable().getName().toLowerCase().trim()).matches() ? Filter.Result.PASS : Filter.Result.DISCARD;
   }

   public Filter and(Filter filter) {
      return Filters.and(this, filter);
   }

   public Filter or(Filter filter) {
      return Filters.or(this, filter);
   }

   public String toString() {
      return "IncludeTableFilter{tableName=" + this.tableName + ", dbName=" + this.dbName + '}';
   }
}
