package com.streamsets.pipeline.lib.salesforce;

import com.google.common.collect.ImmutableMap;
import com.sforce.async.AsyncApiException;
import com.sforce.async.AsyncExceptionCode;
import com.sforce.async.BulkConnection;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.soap.partner.SessionHeader_element;
import com.sforce.soap.partner.fault.ApiFault;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.sforce.ws.SessionRenewer;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.SalesforceFieldDescriptor;
import com.streamsets.pipeline.lib.salesforce.connection.AuthType;
import com.streamsets.pipeline.lib.salesforce.connection.SalesforceJWTResponse;
import com.streamsets.pipeline.lib.salesforce.connection.mutualauth.ClientSSLTransportFactory;
import com.streamsets.pipeline.lib.salesforce.connection.mutualauth.MutualAuthConfigBean;
import com.streamsets.pipeline.lib.salesforce.connection.mutualauth.MutualAuthConnectorConfig;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CommonTokenStream;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.HttpProxy;
import org.eclipse.jetty.client.util.BasicAuthentication;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soql.SOQLLexer;
import soql.SOQLParser;

public class ForceUtils {
   private static final Logger LOG = LoggerFactory.getLogger(ForceUtils.class);
   private static final int MUTUAL_AUTHENTICATION_PORT = 8443;
   public static final String RECORD_ID_OFFSET_PREFIX = "recordId:";
   public static final String EVENT_ID_OFFSET_PREFIX = "eventId:";
   public static final long EVENT_ID_FROM_NOW = -1L;
   private static final long EVENT_ID_FROM_START = -2L;
   public static final String READ_EVENTS_FROM_START = "eventId:-2";
   public static final String READ_EVENTS_FROM_NOW = "eventId:-1";
   public static final String HTTP_PATCH = "PATCH";
   public static final String ID = "Id";
   public static final String NA = "#N/A";

   public static String getExceptionCode(Throwable th) {
      return th instanceof ApiFault ? ((ApiFault)th).getExceptionCode().name() : "";
   }

   public static String getExceptionMessage(Throwable th) {
      return th instanceof ApiFault ? ((ApiFault)th).getExceptionMessage() : th.getMessage();
   }

   private static void setProxyConfig(ForceConfigBean conf, ConnectorConfig config) throws StageException {
      if (conf.connection.useProxy) {
         config.setProxy(conf.connection.proxyHostname, conf.connection.proxyPort);
         if (conf.connection.useProxyCredentials) {
            config.setProxyUsername(conf.connection.proxyUsername.get());
            config.setProxyPassword(conf.connection.proxyPassword.get());
         }
      }

   }

   public static ConnectorConfig createPartnerConfig(ForceConfigBean conf, SessionRenewer sessionRenewer) throws StageException {
      ConnectorConfig config = new ConnectorConfig();
      if (conf.connection.authType.equals(AuthType.BASIC)) {
         config.setUsername(conf.connection.username.get());
         config.setPassword(conf.connection.password.get());
         config.setAuthEndpoint("https://" + conf.connection.authEndpoint + "/services/Soap/u/" + conf.connection.apiVersion);
      } else if (conf.connection.authType.equals(AuthType.OAUTH)) {
         try {
            SalesforceJWTResponse sessionConfig = conf.connection.getSessionConfig();
            config.setServiceEndpoint(sessionConfig.getInstanceUrl() + "/services/Soap/u/" + conf.connection.apiVersion);
            config.setSessionId(sessionConfig.getAccessToken());
         } catch (Exception var4) {
            throw new StageException(Errors.FORCE_47, new Object[0]);
         }
      }

      config.setCompression(conf.useCompression);
      config.setTraceMessage(conf.showTrace);
      config.setSessionRenewer(sessionRenewer);
      setProxyConfig(conf, config);
      return config;
   }

   public static BulkConnection getBulkConnection(ConnectorConfig partnerConfig, ForceConfigBean conf) throws ConnectionException, AsyncApiException, StageException, URISyntaxException {
      ConnectorConfig config = conf.connection.mutualAuth.useMutualAuth ? new MutualAuthConnectorConfig(conf.connection.mutualAuth.getUnderlyingConfig().getSslContext()) : new ConnectorConfig();
      ((ConnectorConfig)config).setSessionId(partnerConfig.getSessionId());
      String soapEndpoint = partnerConfig.getServiceEndpoint();
      String restEndpoint = soapEndpoint.substring(0, soapEndpoint.indexOf("Soap/")) + "async/" + conf.connection.apiVersion;
      ((ConnectorConfig)config).setRestEndpoint(restEndpoint);
      ((ConnectorConfig)config).setCompression(conf.useCompression);
      ((ConnectorConfig)config).setTraceMessage(conf.showTrace);
      ((ConnectorConfig)config).setSessionRenewer(partnerConfig.getSessionRenewer());
      setProxyConfig(conf, (ConnectorConfig)config);
      BulkConnection bulkConnection = new BulkConnection((ConnectorConfig)config);
      if (conf.connection.mutualAuth.useMutualAuth) {
         setupMutualAuthBulk((ConnectorConfig)config, conf.connection.mutualAuth);
      }

      return bulkConnection;
   }

   public static String getSobjectTypeFromQuery(String query) throws StageException {
      try {
         SOQLParser.StatementContext statementContext = getStatementContext(query);
         return statementContext.objectList().getText().toLowerCase();
      } catch (Exception var2) {
         LOG.error(Errors.FORCE_27.getMessage(), query, var2);
         throw new StageException(Errors.FORCE_27, new Object[]{query, var2});
      }
   }

   public static SOQLParser.StatementContext getStatementContext(String query) {
      SOQLLexer lexer = new SOQLLexer(new ANTLRInputStream(query));
      CommonTokenStream tokens = new CommonTokenStream(lexer);
      SOQLParser parser = new SOQLParser(tokens);
      parser.setErrorHandler(new BailErrorStrategy());
      return parser.statement();
   }

   public static int getOperationFromRecord(Record record, SalesforceOperationType defaultOp, UnsupportedOperationAction unsupportedAction, List errorRecords) {
      String op = record.getHeader().getAttribute("sdc.operation.type");
      int opCode = -1;
      if (op != null && !op.isEmpty()) {
         try {
            opCode = SalesforceOperationType.convertToIntCode(op);
         } catch (UnsupportedOperationException | NumberFormatException var7) {
            LOG.debug("Operation obtained from record is not supported. Handle by UnsupportedOperationAction {}. ", unsupportedAction.getLabel(), var7);
            switch (unsupportedAction) {
               case DISCARD:
                  LOG.debug("Discarding record with unsupported operation {}", op);
                  break;
               case SEND_TO_ERROR:
                  LOG.debug("Sending record to error due to unsupported operation {}", op);
                  errorRecords.add(new OnRecordErrorException(record, Errors.FORCE_23, new Object[]{op}));
                  break;
               case USE_DEFAULT:
                  opCode = defaultOp.code;
                  break;
               default:
                  LOG.debug("Sending record to error due to unknown operation {}", op);
            }
         }
      } else {
         opCode = defaultOp.code;
      }

      return opCode;
   }

   public static void setProxy(HttpClient httpClient, ForceConfigBean conf) throws URISyntaxException {
      httpClient.getProxyConfiguration().getProxies().add(new HttpProxy(conf.connection.proxyHostname, conf.connection.proxyPort));
      if (conf.connection.useProxyCredentials) {
         URI proxyURI = new URI("http", null, conf.connection.proxyHostname, conf.connection.proxyPort, null, null, null);
         httpClient.getAuthenticationStore().addAuthentication(new BasicAuthentication(proxyURI, conf.connection.proxyRealm.get(), conf.connection.proxyUsername.get(), conf.connection.proxyPassword.get()));
      }

   }

   public static void setupMutualAuth(ConnectorConfig config, MutualAuthConfigBean mutualAuth) throws URISyntaxException {
      String serviceEndpoint = config.getServiceEndpoint();
      config.setTransportFactory(new ClientSSLTransportFactory(mutualAuth.getUnderlyingConfig().getSslContext()));
      config.setServiceEndpoint(changePort(serviceEndpoint, 8443));
      LOG.debug("Set Service Endpoint to {} for Mutual Authentication", config.getServiceEndpoint());
   }

   public static void setupMutualAuthBulk(ConnectorConfig config, MutualAuthConfigBean mutualAuth) throws URISyntaxException {
      String serviceEndpoint = config.getRestEndpoint();
      config.setTransportFactory(new ClientSSLTransportFactory(mutualAuth.getUnderlyingConfig().getSslContext(), config));
      config.setRestEndpoint(changePort(serviceEndpoint, 8443));
      LOG.debug("Set Service Endpoint to {} for Mutual Authentication", config.getServiceEndpoint());
   }

   private static String changePort(String url, int port) throws URISyntaxException {
      URI uri = new URI(url);
      return (new URI(uri.getScheme(), uri.getUserInfo(), uri.getHost(), port, uri.getPath(), uri.getQuery(), uri.getFragment())).toString();
   }

   public static SslContextFactory makeSslContextFactory(ForceConfigBean conf) throws StageException {
      SslContextFactory sslContextFactory = new SslContextFactory.Server();
      if (conf.connection.mutualAuth.useMutualAuth) {
         sslContextFactory.setKeyStore(conf.connection.mutualAuth.getUnderlyingConfig().getKeyStore());
         sslContextFactory.setKeyStorePassword(conf.connection.mutualAuth.getUnderlyingConfig().keyStorePassword.get());
      }

      return sslContextFactory;
   }

   public static void renewSession(PartnerConnection connection) throws StageException {
      try {
         connection.getConfig().getSessionRenewer().renewSession(connection.getConfig());
      } catch (ConnectionException var2) {
         throw new StageException(Errors.FORCE_59, new Object[]{getExceptionCode(var2), getExceptionMessage(var2)});
      }
   }

   public static void renewSession(BulkConnection connection, AsyncApiException e) throws AsyncApiException {
      if (AsyncExceptionCode.InvalidSessionId.equals(e.getExceptionCode())) {
         ConnectorConfig config = connection.getConfig();

         try {
            SessionRenewer.SessionRenewalHeader sessionHeader = config.getSessionRenewer().renewSession(config);
            config.setSessionId(((SessionHeader_element)sessionHeader.headerElement).getSessionId());
         } catch (ConnectionException var4) {
            LOG.error("Exception renewing session", var4);
            throw e;
         }
      }

   }

   public static void setFieldsInRecordFromPath(Record record, Map fieldMap, Map columnsToFields) {
      Iterator var5 = fieldMap.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String columnName = (String)entry.getKey();
         String fieldPath = (String)columnsToFields.get(columnName.toLowerCase());
         setFieldInRecord(record, entry, fieldPath);
      }

   }

   public static void setFieldsInRecordFromDescriptor(Record record, Map fieldMap, Map columnsToDescriptors) {
      Iterator var5 = fieldMap.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String columnName = (String)entry.getKey();
         SalesforceFieldDescriptor descriptor = (SalesforceFieldDescriptor)columnsToDescriptors.get(columnName.toLowerCase());
         String fieldPath = descriptor == null ? null : descriptor.getSdcField();
         setFieldInRecord(record, entry, fieldPath);
      }

   }

   private static void setFieldInRecord(Record record, Map.Entry entry, String fieldPath) {
      String column = (String)entry.getKey();
      Field field = (Field)entry.getValue();
      String path = fieldPath;
      if (fieldPath == null) {
         Field root = record.get();
         switch (root.getType()) {
            case LIST:
               path = "[" + root.getValueAsList().size() + "]";
               field = Field.create(ImmutableMap.of("header", Field.create(column), "value", field));
               break;
            case LIST_MAP:
            case MAP:
               path = "/" + column;
         }
      }

      record.set(path, field);
   }
}
