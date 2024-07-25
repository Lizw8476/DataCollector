package com.streamsets.pipeline.stage.origin.mysql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;

public class Util {
   private Util() {
   }

   public static String getGlobalVariable(DataSource dataSource, String variable) throws SQLException {
      Connection conn = dataSource.getConnection();

      String var5;
      label99: {
         try {
            Statement stmt;
            label101: {
               stmt = conn.createStatement();

               try {
                  ResultSet rs = stmt.executeQuery(String.format("show global variables like '%s'", variable));

                  label87: {
                     try {
                        if (rs.next()) {
                           var5 = rs.getString(2);
                           break label87;
                        }

                        var5 = "";
                     } catch (Throwable var10) {
                        if (rs != null) {
                           try {
                              rs.close();
                           } catch (Throwable var9) {
                              var10.addSuppressed(var9);
                           }
                        }

                        throw var10;
                     }

                     if (rs != null) {
                        rs.close();
                     }
                     break label101;
                  }

                  if (rs != null) {
                     rs.close();
                  }
               } catch (Throwable var11) {
                  if (stmt != null) {
                     try {
                        stmt.close();
                     } catch (Throwable var8) {
                        var11.addSuppressed(var8);
                     }
                  }

                  throw var11;
               }

               if (stmt != null) {
                  stmt.close();
               }
               break label99;
            }

            if (stmt != null) {
               stmt.close();
            }
         } catch (Throwable var12) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var7) {
                  var12.addSuppressed(var7);
               }
            }

            throw var12;
         }

         if (conn != null) {
            conn.close();
         }

         return var5;
      }

      if (conn != null) {
         conn.close();
      }

      return var5;
   }

   public static String getServerGtidExecuted(DataSource dataSource) throws SQLException {
      return getGlobalVariable(dataSource, "gtid_executed");
   }

   public static String getServerGtidPurged(DataSource dataSource) throws SQLException {
      return getGlobalVariable(dataSource, "gtid_purged");
   }
}
