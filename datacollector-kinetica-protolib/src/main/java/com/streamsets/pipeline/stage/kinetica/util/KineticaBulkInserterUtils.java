package com.streamsets.pipeline.stage.kinetica.util;

import com.gpudb.BulkInserter;
import com.gpudb.GPUdb;
import com.gpudb.GPUdbException;
import com.gpudb.Type;
import com.streamsets.pipeline.stage.kinetica.KineticaConfigBean;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KineticaBulkInserterUtils {
   private static final Logger LOG = LoggerFactory.getLogger(KineticaBulkInserterUtils.class);
   private GPUdb gpudb;
   private Type type;
   private int batchSize;
   private String tableName;
   private String ipRegex;
   boolean isMultiheadIngestDisabled;
   boolean isUpdateOnExistingPrimaryKey;
   private List customWorkerUrlList;

   public KineticaBulkInserterUtils(GPUdb gpudb, Type type, KineticaConfigBean conf) {
      this.gpudb = gpudb;
      this.type = type;
      this.tableName = conf.tableName;
      this.batchSize = conf.batchSize;
      this.ipRegex = conf.ipRegex;
      this.isMultiheadIngestDisabled = conf.disableMultihead;
      this.isUpdateOnExistingPrimaryKey = conf.updateOnExistingPk;
      this.customWorkerUrlList = conf.customWorkerUrlList;
   }

   public BulkInserter createBulkInserter() throws GPUdbException {
      BulkInserter.WorkerList workers = null;
      Iterator iter;
      if (this.isMultiheadIngestDisabled) {
         LOG.info("Kinetica multi-head ingest is disabled");
      } else {
         LOG.info("Kinetica multi-head ingest is enabled");
         if (this.customWorkerUrlList != null && !this.customWorkerUrlList.isEmpty()) {
            LOG.info("Using customWorkerUrlList: {}", String.join(",", this.customWorkerUrlList));
            workers = new BulkInserter.WorkerList();
            iter = this.customWorkerUrlList.iterator();

            while(iter.hasNext()) {
               String workerUrl = (String)iter.next();

               try {
                  workerUrl = workerUrl.trim();
                  if (workerUrl.length() == 0) {
                     throw new GPUdbException("Error: Custom Worker URL entry cannot be an empty string");
                  }

                  URL url = new URL(workerUrl);
                  workers.add(url);
               } catch (MalformedURLException var5) {
                  LOG.error("Malformed URL in customWorkerUrlList");
                  throw new GPUdbException(var5.getMessage());
               }
            }
         } else if (this.ipRegex != null && this.ipRegex.trim().length() > 0) {
            LOG.info("Using ipRegex: '" + this.ipRegex + "'");
            Pattern pattern = Pattern.compile(this.ipRegex);
            workers = new BulkInserter.WorkerList(this.gpudb, pattern);
         } else {
            workers = new BulkInserter.WorkerList(this.gpudb);
         }
      }

      if (workers != null) {
         iter = workers.iterator();

         while(iter.hasNext()) {
            LOG.info("GPUdb BulkInserter worker: " + iter.next());
         }
      }

      HashMap options = new HashMap();
      if (this.isUpdateOnExistingPrimaryKey) {
         LOG.info("Setting update_on_existing_pk = true");
         options.put("update_on_existing_pk", "true");
      } else {
         LOG.info("Setting update_on_existing_pk = false");
         options.put("update_on_existing_pk", "false");
      }

      LOG.info("Creating BulkInserter with batch size: " + this.batchSize);
      return new BulkInserter(this.gpudb, this.tableName, this.type, this.batchSize, options, workers);
   }
}
