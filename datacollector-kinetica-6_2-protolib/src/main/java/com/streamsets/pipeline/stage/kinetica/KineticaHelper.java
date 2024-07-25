package com.streamsets.pipeline.stage.kinetica;

import com.gpudb.BulkInserter;
import com.gpudb.GPUdb;
import com.gpudb.GPUdbException;
import com.gpudb.Type;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.stage.kinetica.util.KineticaBulkInserterUtils;
import com.streamsets.pipeline.stage.kinetica.util.KineticaConnectionUtils;
import com.streamsets.pipeline.stage.kinetica.util.KineticaTableUtils;
import java.util.List;

public class KineticaHelper {
   Type type = null;
   BulkInserter bulkInserter = null;

   public Type getType() {
      return this.type;
   }

   public BulkInserter getBulkInserter() {
      return this.bulkInserter;
   }

   public KineticaHelper(KineticaConfigBean conf, Target.Context context, List issues) {
      try {
         GPUdb gpudb = this.initConnection(conf);

         try {
            this.getTableMetadata(gpudb, conf.tableName);

            try {
               this.bulkInserter = this.createBulkInserter(gpudb, this.type, conf);
            } catch (GPUdbException var6) {
               issues.add(context.createConfigIssue(null, null, Errors.KINETICA_02, new Object[]{var6.toString()}));
            }
         } catch (GPUdbException var7) {
            issues.add(context.createConfigIssue(Groups.TABLE.name(), conf.url, Errors.KINERICA_01, new Object[]{var7.toString()}));
         }
      } catch (StageException | GPUdbException var8) {
         issues.add(context.createConfigIssue(Groups.CONNECTION.name(), conf.url, Errors.KINETICA_00, new Object[]{var8.toString()}));
      }

   }

   private GPUdb initConnection(KineticaConfigBean conf) throws GPUdbException, StageException {
      KineticaConnectionUtils kineticaConnectionUtils = new KineticaConnectionUtils();
      return kineticaConnectionUtils.getGPUdb(conf);
   }

   private void getTableMetadata(GPUdb gpudb, String tableName) throws GPUdbException {
      KineticaTableUtils kineticaTableUtils = new KineticaTableUtils(gpudb, tableName);
      this.type = kineticaTableUtils.getType();
   }

   private BulkInserter createBulkInserter(GPUdb gpudb, Type type, KineticaConfigBean conf) throws GPUdbException {
      KineticaBulkInserterUtils kineticaBulkInserterUtils = new KineticaBulkInserterUtils(gpudb, type, conf);
      return kineticaBulkInserterUtils.createBulkInserter();
   }
}
