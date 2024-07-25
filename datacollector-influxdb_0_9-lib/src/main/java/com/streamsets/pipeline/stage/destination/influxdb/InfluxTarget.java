package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import java.util.Iterator;
import java.util.List;
import org.influxdb.InfluxDB;
import org.influxdb.InfluxDBFactory;
import org.influxdb.dto.BatchPoints;
import org.influxdb.dto.Point;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InfluxTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(InfluxTarget.class);
   private final InfluxConfigBean conf;
   private InfluxDB client;
   private RecordConverter converter;

   public InfluxTarget(InfluxConfigBean conf) {
      this.conf = conf;
   }

   public List init(Stage.Info info, Target.Context context) {
      List issues = super.init(info, context);
      this.client = this.getClient(this.conf);
      if (!this.client.describeDatabases().contains(this.conf.dbName)) {
         if (this.conf.autoCreate) {
            this.client.createDatabase(this.conf.dbName);
         } else {
            issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "dbName", Errors.INFLUX_01, new Object[]{this.conf.dbName}));
         }
      }

      try {
         this.converter = this.createRecordConverter(this.conf.recordConverterType);
      } catch (StageException var5) {
         LOG.error(Errors.INFLUX_05.getMessage(), this.conf.recordConverterType, var5);
         issues.add(((Target.Context)this.getContext()).createConfigIssue("INFLUX", "recordConverterType", Errors.INFLUX_05, new Object[]{this.conf.recordConverterType}));
      }

      return issues;
   }

   private InfluxDB getClient(InfluxConfigBean conf) {
      return InfluxDBFactory.connect(conf.connection.url, conf.connection.username.get(), conf.connection.password.get());
   }

   private RecordConverter createRecordConverter(RecordConverterType recordConverterType) throws StageException {
      if (recordConverterType == RecordConverterType.COLLECTD) {
         return new CollectdRecordConverter(this.conf.fieldMapping);
      } else if (recordConverterType == RecordConverterType.CUSTOM) {
         return new GenericRecordConverter(this.conf.fieldMapping);
      } else {
         throw new StageException(Errors.INFLUX_05, new Object[]{recordConverterType});
      }
   }

   public void write(Batch batch) throws StageException {
      BatchPoints batchPoints = BatchPoints.database(this.conf.dbName).retentionPolicy(this.conf.retentionPolicy).consistency(this.conf.consistencyLevel).build();
      Iterator recordIterator = batch.getRecords();

      while(recordIterator.hasNext()) {
         Record record = (Record)recordIterator.next();
         Iterator var5 = this.converter.getPoints(record).iterator();

         while(var5.hasNext()) {
            Point point = (Point)var5.next();
            batchPoints.point(point);
         }
      }

      this.client.write(batchPoints);
   }
}
