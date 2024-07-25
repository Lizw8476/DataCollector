package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.google.common.annotations.VisibleForTesting;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.elasticsearch.ElasticsearchStageDelegate;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.generator.DataGeneratorFormat;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.config.elasticsearch.ElasticsearchTargetConfig;
import com.streamsets.pipeline.stage.config.elasticsearch.Errors;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TimeZone;
import org.apache.commons.lang.StringUtils;
import org.apache.http.HttpEntity;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.elasticsearch.client.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticsearchTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(ElasticsearchTarget.class);
   private final ElasticsearchTargetConfig conf;
   private ELEval timeDriverEval;
   private final TimeZone timeZone;
   private Date batchTime;
   private ELEval indexEval;
   private ELEval typeEval;
   private ELEval docIdEval;
   private ELEval parentIdEval;
   private ELEval routingEval;
   private ELEval additionalPropertiesEval;
   private DataGeneratorFactory generatorFactory;
   private ErrorRecordHandler errorRecordHandler;
   private ElasticsearchStageDelegate delegate;
   private static final Pattern elVarPattern = Pattern.compile(".*\\$\\{.*:.*\\(.*\\)\\}.*");
   private String additionalProperties;
   private boolean additionalPropertiesIsEval;

   public ElasticsearchTarget(ElasticsearchTargetConfig conf) {
      this.conf = conf;
      if (this.conf.params == null) {
         this.conf.params = new HashMap();
      }

      this.timeZone = TimeZone.getTimeZone(ZoneId.of(conf.timeZoneID));
   }

   private void validateEL(ELEval elEval, String elStr, String config, ErrorCode parseError, ErrorCode evalError, List issues) {
      ELVars vars = ((Target.Context)this.getContext()).createELVars();
      RecordEL.setRecordInContext(vars, ((Target.Context)this.getContext()).createRecord("validateConfigs"));
      TimeEL.setCalendarInContext(vars, Calendar.getInstance());

      try {
         ((Target.Context)this.getContext()).parseEL(elStr);
      } catch (ELEvalException var10) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), config, parseError, new Object[]{var10.toString(), var10}));
         return;
      }

      try {
         elEval.eval(vars, elStr, String.class);
      } catch (ELEvalException var9) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), config, evalError, new Object[]{var9.toString(), var9}));
      }

   }

   private String validateAdditionalProperties(String additionalProperties) {
      additionalProperties = additionalProperties.replace("${record:", "\"${record:");
      additionalProperties = additionalProperties.replace(")}", ")}\"");
      return additionalProperties;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.getContext(), (ToErrorContext)this.getContext());
      this.indexEval = ((Target.Context)this.getContext()).createELEval("indexTemplate");
      this.typeEval = ((Target.Context)this.getContext()).createELEval("typeTemplate");
      this.docIdEval = ((Target.Context)this.getContext()).createELEval("docIdTemplate");
      this.parentIdEval = ((Target.Context)this.getContext()).createELEval("parentIdTemplate");
      this.routingEval = ((Target.Context)this.getContext()).createELEval("routingTemplate");
      this.timeDriverEval = ((Target.Context)this.getContext()).createELEval("timeDriver");
      this.additionalPropertiesEval = ((Target.Context)this.getContext()).createELEval("rawAdditionalProperties");

      try {
         this.getRecordTime(((Target.Context)this.getContext()).createRecord("validateTimeDriver"));
      } catch (ELEvalException var4) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "timeDriverEval", Errors.ELASTICSEARCH_18, new Object[]{var4.getMessage(), var4}));
      }

      this.validateEL(this.indexEval, this.conf.indexTemplate, "elasticSearchConfig.indexTemplate", Errors.ELASTICSEARCH_00, Errors.ELASTICSEARCH_01, issues);
      this.validateEL(this.typeEval, this.conf.typeTemplate, "elasticSearchConfig.typeTemplate", Errors.ELASTICSEARCH_02, Errors.ELASTICSEARCH_03, issues);
      if (!StringUtils.isEmpty(this.conf.docIdTemplate)) {
         this.validateEL(this.typeEval, this.conf.docIdTemplate, "elasticSearchConfig.docIdTemplate", Errors.ELASTICSEARCH_04, Errors.ELASTICSEARCH_05, issues);
      } else if (this.conf.defaultOperation != ElasticsearchOperationType.INDEX) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "elasticSearchConfig.docIdTemplate", Errors.ELASTICSEARCH_19, new Object[]{this.conf.defaultOperation.getLabel()}));
      }

      if (!StringUtils.isEmpty(this.conf.parentIdTemplate)) {
         this.validateEL(this.typeEval, this.conf.parentIdTemplate, "elasticSearchConfig.parentIdTemplate", Errors.ELASTICSEARCH_27, Errors.ELASTICSEARCH_28, issues);
      }

      if (!StringUtils.isEmpty(this.conf.routingTemplate)) {
         this.validateEL(this.typeEval, this.conf.routingTemplate, "elasticSearchConfig.routingTemplate", Errors.ELASTICSEARCH_29, Errors.ELASTICSEARCH_30, issues);
      }

      this.additionalPropertiesIsEval = elVarPattern.matcher(this.conf.rawAdditionalProperties).matches();
      if (this.additionalPropertiesIsEval) {
         this.validateEL(this.additionalPropertiesEval, this.conf.rawAdditionalProperties, "elasticSearchConfig.rawAdditionalProperties", Errors.ELASTICSEARCH_36, Errors.ELASTICSEARCH_37, issues);
         this.additionalProperties = this.validateAdditionalProperties(this.conf.rawAdditionalProperties);
      } else {
         this.additionalProperties = this.conf.rawAdditionalProperties;
      }

      try {
         JsonParser parser = new JsonParser();
         parser.parse(this.additionalProperties).getAsJsonObject();
      } catch (Exception var3) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "rawAdditionalProperties", Errors.ELASTICSEARCH_34, new Object[]{this.additionalProperties, var3.getMessage(), var3}));
      }

      this.delegate = new ElasticsearchStageDelegate(this.getContext(), this.conf);
      issues = this.delegate.init("elasticSearchConfig", issues);
      if (issues.isEmpty() && this.delegate.getMajorVersion() < 8 && StringUtils.isEmpty(this.conf.typeTemplate)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "conf.typeTemplate", Errors.ELASTICSEARCH_54, new Object[0]));
      }

      this.generatorFactory = (DataGeneratorFactory)((DataGeneratorFactoryBuilder)((DataGeneratorFactoryBuilder)(new DataGeneratorFactoryBuilder(this.getContext(), DataGeneratorFormat.JSON)).setMode(Mode.MULTIPLE_OBJECTS)).setCharset(Charset.forName(this.conf.charset))).build();
      return issues;
   }

   public void destroy() {
      if (this.delegate != null) {
         this.delegate.destroy();
      }

      super.destroy();
   }

   @VisibleForTesting
   Date getRecordTime(Record record) throws ELEvalException {
      ELVars variables = ((Target.Context)this.getContext()).createELVars();
      TimeNowEL.setTimeNowInContext(variables, this.getBatchTime());
      RecordEL.setRecordInContext(variables, record);
      return (Date)this.timeDriverEval.eval(variables, this.conf.timeDriver, Date.class);
   }

   @VisibleForTesting
   String getRecordIndex(ELVars elVars, Record record) throws ELEvalException {
      Date date = this.getRecordTime(record);
      if (date != null) {
         Calendar calendar = Calendar.getInstance(this.timeZone);
         calendar.setTime(date);
         TimeEL.setCalendarInContext(elVars, calendar);
      }

      return (String)this.indexEval.eval(elVars, this.conf.indexTemplate, String.class);
   }

   public void write(Batch batch) throws StageException {
      this.setBatchTime();
      ELVars elVars = ((Target.Context)this.getContext()).createELVars();
      TimeNowEL.setTimeNowInContext(elVars, this.getBatchTime());
      Iterator it = batch.getRecords();
      StringBuilder bulkRequest = new StringBuilder();
      List records = new ArrayList();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         records.add(record);

         try {
            RecordEL.setRecordInContext(elVars, record);
            String index = this.getRecordIndex(elVars, record);
            String type = (String)this.typeEval.eval(elVars, this.conf.typeTemplate, String.class);
            String id = null;
            if (!StringUtils.isEmpty(this.conf.docIdTemplate)) {
               id = (String)this.docIdEval.eval(elVars, this.conf.docIdTemplate, String.class);
            }

            String parent = null;
            if (!StringUtils.isEmpty(this.conf.parentIdTemplate)) {
               parent = (String)this.parentIdEval.eval(elVars, this.conf.parentIdTemplate, String.class);
            }

            String routing = null;
            if (!StringUtils.isEmpty(this.conf.routingTemplate)) {
               routing = (String)this.routingEval.eval(elVars, this.conf.routingTemplate, String.class);
            }

            String additionalPropertiesName = null;
            if (this.additionalPropertiesIsEval) {
               additionalPropertiesName = (String)this.additionalPropertiesEval.eval(elVars, this.additionalProperties, String.class);
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataGenerator generator = this.generatorFactory.getGenerator(baos);
            generator.write(record);
            generator.close();
            int opCode = -1;
            String opType = record.getHeader().getAttribute("sdc.operation.type");
            String recordJson = (new String(baos.toByteArray(), StandardCharsets.UTF_8)).replace("\n", "");
            if (!StringUtils.isEmpty(opType)) {
               opCode = this.treatEmptyOperationType(record, opCode, opType);
            } else {
               opCode = this.conf.defaultOperation.code;
            }

            bulkRequest.append(this.getOperation(index, type, id, parent, routing, additionalPropertiesName, recordJson, opCode));
         } catch (IOException var18) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ELASTICSEARCH_15, new Object[]{record.getHeader().getSourceId(), Optional.ofNullable(var18.getMessage()).orElse("no details provided"), var18}));
         }
      }

      if (!records.isEmpty()) {
         try {
            HttpEntity entity = new StringEntity(bulkRequest.toString(), ContentType.APPLICATION_JSON);
            Response response = this.delegate.performRequest("POST", "/_bulk", this.conf.params, entity, this.delegate.getAuthenticationHeader(this.conf.connection.securityConfig.securityUser.get(), this.conf.connection.securityConfig.securityPassword.get()));
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            response.getEntity().writeTo(baos);
            JsonObject json = (new JsonParser()).parse(baos.toString()).getAsJsonObject();
            baos.close();
            boolean errors = json.get("errors").getAsBoolean();
            if (errors) {
               List errorItems;
               switch (((Target.Context)this.getContext()).getOnErrorRecord()) {
                  case DISCARD:
                     break;
                  case TO_ERROR:
                     errorItems = this.extractErrorItems(json);
                     Iterator var26 = errorItems.iterator();

                     while(var26.hasNext()) {
                        ErrorItem item = (ErrorItem)var26.next();
                        Record record = (Record)records.get(item.index);
                        ((Target.Context)this.getContext()).toError(record, Errors.ELASTICSEARCH_16, new Object[]{record.getHeader().getSourceId(), item.reason});
                     }

                     return;
                  case STOP_PIPELINE:
                     errorItems = this.extractErrorItems(json);
                     throw new StageException(Errors.ELASTICSEARCH_17, new Object[]{errorItems.size(), "one or more operations failed"});
                  default:
                     throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{((Target.Context)this.getContext()).getOnErrorRecord()}));
               }
            }
         } catch (IOException var19) {
            this.errorRecordHandler.onError(records, new StageException(Errors.ELASTICSEARCH_17, new Object[]{records.size(), Optional.ofNullable(var19.getMessage()).orElse("no details provided"), var19}));
         }
      }

   }

   private int treatEmptyOperationType(Record record, int opCode, String opType) {
      try {
         opCode = ElasticsearchOperationType.convertToIntCode(opType);
      } catch (UnsupportedOperationException | NumberFormatException var5) {
         switch (this.conf.unsupportedAction) {
            case DISCARD:
               LOG.debug("Discarding record with unsupported operation {}", opType);
               break;
            case SEND_TO_ERROR:
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ELASTICSEARCH_13, new Object[]{var5.getMessage(), var5}));
               break;
            case USE_DEFAULT:
               opCode = this.conf.defaultOperation.code;
               break;
            default:
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.ELASTICSEARCH_14, new Object[]{var5.getMessage(), var5}));
         }
      }

      return opCode;
   }

   Date setBatchTime() {
      this.batchTime = new Date();
      return this.batchTime;
   }

   Date getBatchTime() {
      return this.batchTime;
   }

   private String getOperation(String index, String type, String id, String parent, String routing, String additionalProperties, String record, int opCode) {
      StringBuilder operationStringBuilder = new StringBuilder();
      operationStringBuilder.append(this.getOperationMetadata(OperationType.getOperationMetadataFromOPCode(opCode), index, type, id, parent, routing, additionalProperties));
      switch (opCode) {
         case 1:
         case 4:
            operationStringBuilder.append(String.format("%s%n", record));
         case 2:
            break;
         case 3:
            operationStringBuilder.append(String.format("{\"doc\":%s}%n", record));
            break;
         case 5:
         case 6:
         case 7:
         default:
            LOG.error("Operation {} not supported", opCode);
            throw new UnsupportedOperationException(String.format("Unsupported Operation: %s", opCode));
         case 8:
            operationStringBuilder.append(String.format("{\"doc_as_upsert\": \"true\", \"doc\":%s}%n", record));
      }

      return operationStringBuilder.toString();
   }

   private String getOperationMetadata(String operation, String index, String type, String id, String parent, String routing, String additionalPropertiesValue) {
      StringBuilder operationMetadata = new StringBuilder();
      operationMetadata.append(this.getBasicMetadata(operation, index, type));
      if (!StringUtils.isEmpty(id)) {
         operationMetadata.append(String.format(",\"_id\":\"%s\"", id));
      }

      if (!StringUtils.isEmpty(parent)) {
         operationMetadata.append(String.format(",\"parent\":\"%s\"", parent));
      }

      if (!StringUtils.isEmpty(routing)) {
         operationMetadata.append(String.format(",\"routing\":\"%s\"", routing));
      }

      if (!StringUtils.isEmpty(additionalPropertiesValue)) {
         operationMetadata.append(this.addAdditionalProperties(additionalPropertiesValue));
      }

      operationMetadata.append(String.format("}}%n"));
      return operationMetadata.toString();
   }

   public String getBasicMetadata(String operation, String index, String type) {
      String metadata;
      if (this.delegate.getMajorVersion() >= 8) {
         metadata = String.format("{\"%s\":{\"_index\":\"%s\"", operation, index);
         if (!StringUtils.isEmpty(type)) {
            LOG.warn("Mappings are not supported in version {}, ignoring them", this.delegate.getMajorVersion());
         }
      } else {
         metadata = String.format("{\"%s\":{\"_index\":\"%s\",\"_type\":\"%s\"", operation, index, type);
      }

      return metadata;
   }

   @VisibleForTesting
   String addAdditionalProperties(String additionalProperties) {
      JsonParser parser = new JsonParser();
      JsonObject additionalPropertiesAsJson = parser.parse(additionalProperties).getAsJsonObject();
      StringBuilder sb = new StringBuilder();
      additionalPropertiesAsJson.entrySet().forEach((e) -> {
         sb.append(String.format(",\"%s\":%s", e.getKey(), e.getValue()));
      });
      return sb.toString();
   }

   private List extractErrorItems(JsonObject json) {
      List errorItems = new ArrayList();
      JsonArray items = json.getAsJsonArray("items");

      for(int i = 0; i < items.size(); ++i) {
         JsonObject item = ((JsonElement)((Map.Entry)items.get(i).getAsJsonObject().entrySet().iterator().next()).getValue()).getAsJsonObject();
         int status = item.get("status").getAsInt();
         if (status >= 400) {
            Object error = item.get("error");
            if (error instanceof JsonObject) {
               errorItems.add(new ErrorItem(i, item.getAsJsonObject("error").get("reason").getAsString()));
            } else if (error instanceof JsonPrimitive) {
               errorItems.add(new ErrorItem(i, item.getAsJsonPrimitive("error").getAsString()));
            } else {
               errorItems.add(new ErrorItem(i, ""));
            }
         }
      }

      return errorItems;
   }

   private static class ErrorItem {
      int index;
      String reason;

      ErrorItem(int index, String reason) {
         this.index = index;
         this.reason = reason;
      }
   }
}
