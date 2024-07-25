package com.streamsets.pipeline.stage.destination.hbase;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueList;
import com.streamsets.pipeline.api.lineage.ExtendedPropertyValueString;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.hbase.api.HBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.HBaseFactory;
import com.streamsets.pipeline.hbase.api.HBaseProducer;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.ColumnInfo;
import com.streamsets.pipeline.hbase.api.common.producer.Groups;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseTarget.class);
   private static final String HBASE_FIELD_COLUMN_MAPPING = "hbaseFieldColumnMapping";
   private final String hbaseRowKey;
   private final List hbaseFieldColumnMapping;
   private final Map columnMappings = new HashMap();
   private final StorageType rowKeyStorageType;
   private final boolean implicitFieldMapping;
   private final boolean ignoreMissingField;
   private final boolean ignoreInvalidColumn;
   private final boolean validateTableExistence;
   private final String timeDriver;
   private final HBaseConnectionConfig conf;
   private HBaseConnectionHelper hbaseConnectionHelper;
   private HBaseProducer hbaseProducer;

   public HBaseTarget(HBaseConnectionConfig conf, String hbaseRowKey, StorageType rowKeyStorageType, List hbaseFieldColumnMapping, boolean implicitFieldMapping, boolean ignoreMissingField, boolean ignoreInvalidColumn, boolean validateTableExistence, String timeDriver) {
      this.conf = conf;
      if (conf.zookeeperQuorum != null) {
         this.conf.zookeeperQuorum = conf.zookeeperQuorum.trim().replace(" ", "");
      }

      this.hbaseRowKey = hbaseRowKey;
      this.hbaseFieldColumnMapping = hbaseFieldColumnMapping;
      this.rowKeyStorageType = rowKeyStorageType;
      this.implicitFieldMapping = implicitFieldMapping;
      this.ignoreMissingField = ignoreMissingField;
      this.ignoreInvalidColumn = ignoreInvalidColumn;
      this.validateTableExistence = validateTableExistence;
      this.timeDriver = timeDriver;
   }

   protected List init() {
      List issues = super.init();
      ErrorRecordHandler errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.hbaseProducer = HBaseFactory.createProducer(this.getContext(), this.conf, errorRecordHandler);
      this.hbaseConnectionHelper = this.hbaseProducer.getHBaseConnectionHelper();
      this.hbaseConnectionHelper.createHBaseConfiguration(issues, this.getContext(), Groups.HBASE.name(), this.conf.hbaseConfDir, this.conf.tableName, this.conf.hbaseConfigs);
      if (this.isReallyHBase()) {
         this.hbaseProducer.validateQuorumConfigs(issues);
      }

      this.hbaseConnectionHelper.validateSecurityConfigs(issues, this.getContext(), Groups.HBASE.name(), this.conf.hbaseUser, this.conf.kerberosAuth);
      if (issues.isEmpty()) {
         AbstractHBaseConnectionHelper.setIfNotNull("hbase.zookeeper.quorum", this.conf.zookeeperQuorum);
         this.hbaseConnectionHelper.setConfigurationIntProperty("hbase.zookeeper.property.clientPort", this.conf.clientPort);
         AbstractHBaseConnectionHelper.setIfNotNull("zookeeper.znode.parent", this.conf.zookeeperParentZNode);
      }

      HTableDescriptor hTableDescriptor = null;
      if (issues.isEmpty() && this.validateTableExistence) {
         try {
            hTableDescriptor = (HTableDescriptor)this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
               if (this.isReallyHBase()) {
                  this.hbaseProducer.checkHBaseAvailable(issues);
               }

               return this.hbaseConnectionHelper.checkConnectionAndTableExistence(issues, this.getContext(), Groups.HBASE.name(), this.conf.tableName);
            });
         } catch (IOException | InterruptedException var13) {
            LOG.error("Unexpected exception: {}", var13.toString(), var13);
            throw Throwables.propagate(var13);
         }
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         if (!this.timeDriver.trim().isEmpty()) {
            try {
               this.hbaseProducer.setBatchTime();
               this.hbaseProducer.getRecordTime(((Target.Context)this.getContext()).createRecord("validateTimeDriver"), this.timeDriver);
            } catch (OnRecordErrorException var12) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "timeDriverEval", Errors.HBASE_33, new Object[]{var12.getCause().toString(), var12.getCause()}));
            }
         }

         this.validateStorageTypes(issues);
         Iterator var4;
         HBaseFieldMappingConfig column;
         HBaseColumn hBaseColumn;
         if (issues.isEmpty() && hTableDescriptor != null) {
            var4 = this.hbaseFieldColumnMapping.iterator();

            label116:
            while(true) {
               while(true) {
                  if (!var4.hasNext()) {
                     break label116;
                  }

                  column = (HBaseFieldMappingConfig)var4.next();
                  hBaseColumn = this.hbaseConnectionHelper.getColumn(column.columnName);
                  if (hBaseColumn.getCf().isPresent() && hBaseColumn.getQualifier().isPresent()) {
                     if (hTableDescriptor.getFamily((byte[])hBaseColumn.getCf().get()) == null) {
                        issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "hbaseFieldColumnMapping", Errors.HBASE_32, new Object[]{column.columnName, this.conf.tableName}));
                     } else {
                        this.columnMappings.put(column.columnValue, new ColumnInfo(hBaseColumn, column.columnStorageType));
                     }
                  } else {
                     issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "hbaseFieldColumnMapping", Errors.HBASE_28, new Object[]{column.columnName, ':'}));
                  }
               }
            }
         } else if (issues.isEmpty() && !this.validateTableExistence) {
            var4 = this.hbaseFieldColumnMapping.iterator();

            label103:
            while(true) {
               while(true) {
                  if (!var4.hasNext()) {
                     break label103;
                  }

                  column = (HBaseFieldMappingConfig)var4.next();
                  hBaseColumn = this.hbaseConnectionHelper.getColumn(column.columnName);
                  if (hBaseColumn.getCf().isPresent() && hBaseColumn.getQualifier().isPresent()) {
                     this.columnMappings.put(column.columnValue, new ColumnInfo(hBaseColumn, column.columnStorageType));
                  } else {
                     issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "hbaseFieldColumnMapping", Errors.HBASE_28, new Object[]{column.columnName, ':'}));
                  }
               }
            }
         }

         try {
            this.hbaseProducer.createTable(this.conf.tableName);
         } catch (IOException | InterruptedException var11) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "tableName", Errors.HBASE_42, new Object[]{this.conf.tableName}));
         }

         if (!issues.isEmpty()) {
            return issues;
         } else {
            LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_WRITTEN);
            event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.conf.tableName);
            event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.HBASE.name());
            List names = new ArrayList();
            Iterator var16 = this.hbaseFieldColumnMapping.iterator();

            while(var16.hasNext()) {
               HBaseFieldMappingConfig column = (HBaseFieldMappingConfig)var16.next();
               if (column.columnName.isEmpty()) {
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "hbaseFieldColumnMapping", Errors.HBASE_18, new Object[0]));
                  return issues;
               }

               names.add(column.columnName);
            }

            if (!names.isEmpty()) {
               event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, StringUtils.join(names, ", "));
            } else if (this.implicitFieldMapping) {
               event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, "Implicit Field Mapping");
            }

            Map props = new HashMap();
            props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
            props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
            props.put(LineageEventKeyType.LEVEL_2.getLabel(), this.conf.tableName);
            props.put(LineageEventKeyType.LEVEL_3.getLabel(), LineageEventValueType.NONE.getLabel());
            event.setProperties(props);
            if (!this.hbaseFieldColumnMapping.isEmpty()) {
               List columnsList = new ArrayList();
               Iterator var8 = this.hbaseFieldColumnMapping.iterator();

               while(var8.hasNext()) {
                  HBaseFieldMappingConfig c = (HBaseFieldMappingConfig)var8.next();
                  Map prop = new HashMap();
                  prop.put(LineageEventKeyType.FIELD_NAME.getLabel(), new ExtendedPropertyValueString(c.columnName));
                  prop.put(LineageEventKeyType.FIELD_TYPE.getLabel(), new ExtendedPropertyValueString(c.columnStorageType.getLabel()));
                  columnsList.add(prop);
               }

               Map extendedProperties = new HashMap();
               extendedProperties.put(LineageEventKeyType.FIELDS.getLabel(), new ExtendedPropertyValueList(columnsList));
               event.setExtendedProperties(extendedProperties);
            }

            ((Target.Context)this.getContext()).publishLineageEvent(event);
            return issues;
         }
      }
   }

   protected boolean isReallyHBase() {
      return true;
   }

   public void destroy() {
      super.destroy();
      this.hbaseProducer.destroyTable();
   }

   private void validateStorageTypes(List issues) {
      switch (this.rowKeyStorageType) {
         case BINARY:
         case TEXT:
            break;
         default:
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "rowKeyStorageType", Errors.HBASE_14, new Object[]{this.rowKeyStorageType}));
      }

      if (!this.hbaseFieldColumnMapping.isEmpty()) {
         Iterator var2 = this.hbaseFieldColumnMapping.iterator();

         while(var2.hasNext()) {
            HBaseFieldMappingConfig hbaseFieldMappingConfig = (HBaseFieldMappingConfig)var2.next();
            switch (hbaseFieldMappingConfig.columnStorageType) {
               case BINARY:
               case TEXT:
               case JSON_STRING:
                  break;
               default:
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "columnStorageType", Errors.HBASE_15, new Object[]{hbaseFieldMappingConfig.columnStorageType}));
            }
         }
      } else if (!this.implicitFieldMapping) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HBASE.name(), "hbaseFieldColumnMapping", Errors.HBASE_18, new Object[0]));
      }

   }

   public void write(Batch batch) throws StageException {
      this.hbaseProducer.setBatchTime();

      try {
         this.hbaseConnectionHelper.getUGI().doAs((PrivilegedExceptionAction<FileSystem>)() -> {
            this.writeBatch(batch);
            return null;
         });
      } catch (Exception var3) {
         throw throwStageException(var3);
      }
   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof StageException) {
         return (StageException)e;
      } else {
         if (e instanceof RuntimeException) {
            Throwable cause = e.getCause();
            if (cause != null) {
               return new StageException(Errors.HBASE_26, new Object[]{cause, cause});
            }
         }

         return new StageException(Errors.HBASE_26, new Object[]{e, e});
      }
   }

   private void writeBatch(Batch batch) throws StageException {
      this.hbaseProducer.writeRecordsInHBase(batch, this.rowKeyStorageType, this.hbaseRowKey, this.timeDriver, this.columnMappings, this.ignoreMissingField, this.implicitFieldMapping, this.ignoreInvalidColumn);
   }

   @VisibleForTesting
   Configuration getHBaseConfiguration() {
      return this.hbaseConnectionHelper.getHBaseConfiguration();
   }
}
