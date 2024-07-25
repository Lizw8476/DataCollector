package com.streamsets.pipeline.stage.devtest.replaying;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class SnapshotReplaySource extends BaseSource {
   private final String snapshotInputFilePath;
   private InputStream snapshotInputStream;
   private final String stageInstanceName;
   private final ObjectMapper objectMapper;
   private final List allRecords;
   private int recordIndex;
   static final byte BASE_MAGIC_NUMBER = -96;
   static final byte JSON1_MAGIC_NUMBER = -95;

   public SnapshotReplaySource(String snapshotFilePath, String stageInstanceName) {
      this(snapshotFilePath, null, stageInstanceName);
   }

   public SnapshotReplaySource(String snapshotInputFilePath, InputStream snapshotInputStream, String stageInstanceName) {
      this.allRecords = new LinkedList();
      this.recordIndex = 0;
      this.snapshotInputFilePath = snapshotInputFilePath;
      this.snapshotInputStream = snapshotInputStream;
      this.stageInstanceName = stageInstanceName;
      this.objectMapper = new ObjectMapper();
   }

   public List init() {
      List issues = new ArrayList();
      if (this.snapshotInputStream == null && this.snapshotInputFilePath != null && !this.snapshotInputFilePath.isEmpty()) {
         Path path = Paths.get(this.snapshotInputFilePath);
         if (!Files.exists(path, new LinkOption[0])) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(SnapshotReplaySourceGroups.REPLAY.getLabel(), "snapshotFilePath", Errors.REPLAY_04, new Object[]{this.snapshotInputFilePath}));
         }

         try {
            this.snapshotInputStream = new FileInputStream(this.snapshotInputFilePath);
         } catch (FileNotFoundException var16) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(SnapshotReplaySourceGroups.REPLAY.getLabel(), "snapshotFilePath", Errors.REPLAY_03, new Object[]{this.snapshotInputFilePath, var16.getMessage(), var16}));
         }
      }

      if (issues.isEmpty()) {
         try {
            Map snapshotData = (Map)this.objectMapper.readValue(this.snapshotInputStream, Map.class);
            List snapshotBatches = (List)((List)snapshotData.get("snapshotBatches")).get(0);
            boolean foundStage = false;
            Iterator snapshotBatchIter = snapshotBatches.iterator();

            Map snapshotBatch;
            do {
               if (foundStage || !snapshotBatchIter.hasNext()) {
                  return issues;
               }

               snapshotBatch = (Map)snapshotBatchIter.next();
            } while(!this.stageInstanceName.isEmpty() && !snapshotBatch.get("instanceName").equals(this.stageInstanceName));

            Map outputRecords = (Map)snapshotBatch.get("output");
            List records = (List)outputRecords.values().iterator().next();
            Iterator var9 = records.iterator();

            while(var9.hasNext()) {
               Map record = (Map)var9.next();
               new StringWriter();
               ByteArrayOutputStream baos = new ByteArrayOutputStream();
               this.objectMapper.writer().writeValue(baos, record);
               byte[] inputBytes = new byte[baos.size() + 1];
               inputBytes[0] = -95;
               System.arraycopy(baos.toByteArray(), 0, inputBytes, 1, baos.size());
               RecordReader recordReader = ((ContextExtensions)this.getContext()).createRecordReader(new ByteArrayInputStream(inputBytes), 0L, Integer.MAX_VALUE);
               Record recordObj = recordReader.readRecord();
               this.allRecords.add(recordObj);
            }
         } catch (IOException var17) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(SnapshotReplaySourceGroups.REPLAY.getLabel(), "snapshotFilePath", Errors.REPLAY_03, new Object[]{var17.getMessage(), var17}));
         }
      }

      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int numProduced = 0;

      while(numProduced++ < maxBatchSize) {
         batchMaker.addRecord((Record)this.allRecords.get(this.recordIndex++), new String[0]);
         if (this.recordIndex > this.allRecords.size() - 1) {
            this.recordIndex = 0;
         }
      }

      return String.valueOf(this.recordIndex);
   }
}
