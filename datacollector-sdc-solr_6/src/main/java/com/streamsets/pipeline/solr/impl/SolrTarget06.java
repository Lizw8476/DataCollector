package com.streamsets.pipeline.solr.impl;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.solr.api.Errors;
import com.streamsets.pipeline.solr.api.SdcSolrTarget;
import com.streamsets.pipeline.solr.api.SolrInstanceAPIType;
import java.io.IOException;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.impl.CloudSolrClient;
import org.apache.solr.client.solrj.impl.HttpClientUtil;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.request.schema.SchemaRequest;
import org.apache.solr.client.solrj.response.schema.SchemaRepresentation;
import org.apache.solr.client.solrj.response.schema.SchemaResponse;
import org.apache.solr.common.SolrInputDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SolrTarget06 implements SdcSolrTarget {
   private static final Logger LOG = LoggerFactory.getLogger(SolrTarget06.class);
   private static final String VERSION = "6.1.0";
   private SolrClient solrClient;
   private final String solrURI;
   private final String zookeeperConnect;
   private final String defaultCollection;
   private final String instanceType;
   private final boolean kerberosAuth;
   private final boolean skipValidation;
   private final boolean ignoreOptionalFields;
   private final boolean waitFlush;
   private final boolean waitSearcher;
   private final boolean softCommit;
   private final int connectionTimeout;
   private final int socketTimeout;
   private List requiredFieldNamesMap;
   private List optionalFieldNamesMap;

   public SolrTarget06(String instanceType, String solrURI, String zookeeperConnect, String defaultCollection, boolean kerberosAuth, boolean skipValidation, boolean waitFlush, boolean waitSearcher, boolean softCommit, boolean ignoreOptionalFields, int connectionTimeout, int socketTimeout) {
      this.instanceType = instanceType;
      this.solrURI = solrURI;
      this.zookeeperConnect = zookeeperConnect;
      this.defaultCollection = defaultCollection;
      this.kerberosAuth = kerberosAuth;
      this.skipValidation = skipValidation;
      this.waitFlush = waitFlush;
      this.waitSearcher = waitSearcher;
      this.softCommit = softCommit;
      this.ignoreOptionalFields = ignoreOptionalFields;
      this.requiredFieldNamesMap = new ArrayList();
      this.optionalFieldNamesMap = new ArrayList();
      this.connectionTimeout = connectionTimeout;
      this.socketTimeout = socketTimeout;
   }

   public void init() throws Exception {
      this.solrClient = this.getSolrClient();
      if (!this.skipValidation) {
         this.solrClient.ping();
      }

      this.getRequiredFieldNames();
      if (!this.ignoreOptionalFields) {
         this.getOptionalFieldNames();
      }

   }

   public List getRequiredFieldNamesMap() {
      return this.requiredFieldNamesMap;
   }

   private void getRequiredFieldNames() throws SolrServerException, IOException {
      SchemaRequest schemaRequest = new SchemaRequest();
      SchemaResponse schemaResponse = (SchemaResponse)schemaRequest.process(this.solrClient);
      SchemaRepresentation schemaRepresentation = schemaResponse.getSchemaRepresentation();
      List fields = schemaRepresentation.getFields();
      Iterator var5 = fields.iterator();

      while(var5.hasNext()) {
         Map field = (Map)var5.next();
         if (field.containsKey("required") && field.get("required").equals(true)) {
            this.requiredFieldNamesMap.add(field.get("name").toString());
         }
      }

   }

   public List getOptionalFieldNamesMap() {
      return this.optionalFieldNamesMap;
   }

   private void getOptionalFieldNames() throws SolrServerException, IOException {
      SchemaRequest schemaRequest = new SchemaRequest();
      SchemaResponse schemaResponse = (SchemaResponse)schemaRequest.process(this.solrClient);
      SchemaRepresentation schemaRepresentation = schemaResponse.getSchemaRepresentation();
      List fields = schemaRepresentation.getFields();
      Iterator var5 = fields.iterator();

      while(true) {
         Map field;
         do {
            if (!var5.hasNext()) {
               return;
            }

            field = (Map)var5.next();
         } while(field.containsKey("required") && !field.get("required").equals(false));

         this.optionalFieldNamesMap.add(field.get("name").toString());
      }
   }

   private SolrClient getSolrClient() throws MalformedURLException {
      if (this.kerberosAuth) {
         this.addSecurityProperties();
      }

      if (SolrInstanceAPIType.SINGLE_NODE.toString().equals(this.instanceType)) {
         HttpSolrClient solrClient = (new HttpSolrClient.Builder(this.solrURI)).build();
         solrClient.setConnectionTimeout(this.connectionTimeout);
         solrClient.setSoTimeout(this.socketTimeout);
         return solrClient;
      } else {
         CloudSolrClient cloudSolrClient = (new CloudSolrClient.Builder()).withZkHost(this.zookeeperConnect).build();
         cloudSolrClient.setDefaultCollection(this.defaultCollection);
         return cloudSolrClient;
      }
   }

   private void addSecurityProperties() {
      HttpClientUtil.setConfigurer(new SdcKrb5HttpClientConfigurer());
   }

   public void destroy() throws IOException {
      if (this.solrClient != null) {
         this.solrClient.close();
      }

   }

   public void add(Map fieldMap) throws StageException {
      SolrInputDocument document = this.createDocument(fieldMap);

      try {
         this.solrClient.add(document);
      } catch (IOException | SolrServerException var4) {
         throw new StageException(Errors.SOLR_04, new Object[]{var4.toString(), var4});
      }
   }

   public void add(List fieldMaps) throws StageException {
      List documents = new ArrayList();
      Iterator var3 = fieldMaps.iterator();

      while(var3.hasNext()) {
         Map fieldMap = (Map)var3.next();
         SolrInputDocument document = this.createDocument(fieldMap);
         documents.add(document);
      }

      try {
         this.solrClient.add(documents);
      } catch (IOException | HttpSolrClient.RemoteSolrException | SolrServerException var6) {
         throw new StageException(Errors.SOLR_04, new Object[]{var6.toString(), var6});
      }
   }

   private SolrInputDocument createDocument(Map fieldMap) {
      SolrInputDocument document = new SolrInputDocument(new String[0]);
      Iterator var3 = fieldMap.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         document.addField((String)entry.getKey(), entry.getValue());
      }

      return document;
   }

   public void commit() throws StageException {
      try {
         this.solrClient.commit(this.waitFlush, this.waitSearcher, this.softCommit);
      } catch (IOException | SolrServerException var2) {
         throw new StageException(Errors.SOLR_05, new Object[]{var2.toString(), var2});
      }
   }

   public String getVersion() {
      return "6.1.0";
   }
}
