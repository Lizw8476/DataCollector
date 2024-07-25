package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.stage.config.SapHanaHikariPoolConfigBean;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;

public class SapHanaSource extends JdbcSource {
   private Map clientInfo;
   private SapHanaHikariPoolConfigBean configBean;

   public SapHanaSource(boolean isIncrementalMode, String query, String initialOffset, String offsetColumn, boolean disableValidation, int txnMaxSize, JdbcRecordType jdbcRecordType, CommonSourceConfigBean commonSourceConfigBean, boolean createJDBCNsHeaders, String jdbcNsHeaderPrefix, SapHanaHikariPoolConfigBean hikariConfigBean, UnknownTypeAction unknownTypeAction, long queryInterval) {
      super(isIncrementalMode, query, initialOffset, offsetColumn, disableValidation, "", txnMaxSize, jdbcRecordType, commonSourceConfigBean, createJDBCNsHeaders, jdbcNsHeaderPrefix, hikariConfigBean, unknownTypeAction, queryInterval);
      this.configBean = hikariConfigBean;
   }

   protected Connection getProduceConnection() throws SQLException {
      Connection produceConnection = super.getProduceConnection();
      this.clientInfo = new HashMap();
      if (this.configBean.pullClientInfoSAP) {
         Properties ci = produceConnection.getClientInfo();
         if (ci != null) {
            Iterator var3 = ci.entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry element = (Map.Entry)var3.next();
               String key = (String)element.getKey();
               String val = (String)element.getValue();
               this.clientInfo.put(key, val);
            }
         }
      }

      return produceConnection;
   }

   protected Record processRow(ResultSet resultSet, long rowCount) throws SQLException {
      Record record = super.processRow(resultSet, rowCount);
      if (this.clientInfo != null) {
         Iterator var5 = this.clientInfo.keySet().iterator();

         while(var5.hasNext()) {
            String key = (String)var5.next();
            record.getHeader().setAttribute("SapHANA." + key, (String)this.clientInfo.get(key));
         }
      }

      return record;
   }

   protected Statement getStatement(Connection connection, int resultSetType, int resultSetConcurrency) throws SQLException {
      return connection.prepareStatement(this.getPreparedQuery(), resultSetType, resultSetConcurrency);
   }

   protected ResultSet executeQuery(Statement statement, String preparedQuery) throws SQLException {
      PreparedStatement preparedStatement = (PreparedStatement)statement;
      return preparedStatement.executeQuery();
   }
}
