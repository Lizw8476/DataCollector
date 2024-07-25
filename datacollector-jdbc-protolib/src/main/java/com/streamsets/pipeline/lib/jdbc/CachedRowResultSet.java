package com.streamsets.pipeline.lib.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

public class CachedRowResultSet extends ManagedResultSet {
   Map cachedObjects = new HashMap();

   public CachedRowResultSet(Statement statement, @NotNull ResultSet resultSet) {
      super(statement, resultSet);
   }

   public Object getObject(int columnIndex) throws SQLException {
      this.checkResultSetState();
      if (this.cachedObjects.containsKey(columnIndex)) {
         return this.cachedObjects.get(columnIndex);
      } else {
         Object value = super.getObject(columnIndex);
         this.cachedObjects.put(columnIndex, value);
         return value;
      }
   }

   public void close() throws SQLException {
      super.close();
      this.cachedObjects.clear();
      this.cachedObjects = null;
   }

   public boolean next() throws SQLException {
      this.cachedObjects.clear();
      return super.next();
   }
}
