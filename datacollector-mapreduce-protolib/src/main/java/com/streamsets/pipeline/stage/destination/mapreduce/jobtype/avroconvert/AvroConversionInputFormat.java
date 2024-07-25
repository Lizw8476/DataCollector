package com.streamsets.pipeline.stage.destination.mapreduce.jobtype.avroconvert;

import com.google.common.collect.ImmutableList;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.List;
import org.apache.hadoop.io.Writable;
import org.apache.hadoop.mapreduce.InputFormat;
import org.apache.hadoop.mapreduce.InputSplit;
import org.apache.hadoop.mapreduce.JobContext;
import org.apache.hadoop.mapreduce.RecordReader;
import org.apache.hadoop.mapreduce.TaskAttemptContext;

public class AvroConversionInputFormat extends InputFormat {
   public List getSplits(JobContext jobContext) throws IOException, InterruptedException {
      return ImmutableList.of(new FileSplit(jobContext.getConfiguration().get(AvroConversionCommonConstants.INPUT_FILE), jobContext.getConfiguration().get(AvroConversionCommonConstants.OUTPUT_DIR)));
   }

   public RecordReader createRecordReader(InputSplit inputSplit, TaskAttemptContext taskAttemptContext) throws IOException, InterruptedException {
      return new FileRecordReader(inputSplit, taskAttemptContext);
   }

   public static class FileSplit extends InputSplit implements Writable {
      String input;
      String output;

      public FileSplit() {
      }

      public FileSplit(String input, String output) {
         this.input = input;
         this.output = output;
      }

      public long getLength() throws IOException, InterruptedException {
         return 1L;
      }

      public String[] getLocations() throws IOException, InterruptedException {
         return new String[0];
      }

      public void write(DataOutput dataOutput) throws IOException {
         dataOutput.writeUTF(this.input);
         dataOutput.writeUTF(this.output);
      }

      public void readFields(DataInput dataInput) throws IOException {
         this.input = dataInput.readUTF();
         this.output = dataInput.readUTF();
      }
   }

   public static class FileRecordReader extends RecordReader {
      FileSplit split;
      boolean processed;

      public FileRecordReader(InputSplit inputSplit, TaskAttemptContext taskAttemptContext) throws IOException, InterruptedException {
         this.initialize(inputSplit, taskAttemptContext);
      }

      public void initialize(InputSplit inputSplit, TaskAttemptContext taskAttemptContext) throws IOException, InterruptedException {
         this.split = (FileSplit)inputSplit;
         this.processed = false;
      }

      public boolean nextKeyValue() throws IOException, InterruptedException {
         boolean ret = !this.processed;
         this.processed = true;
         return ret;
      }

      public String getCurrentKey() throws IOException, InterruptedException {
         return this.split.input;
      }

      public String getCurrentValue() throws IOException, InterruptedException {
         return this.split.output;
      }

      public float getProgress() throws IOException, InterruptedException {
         return 0.0F;
      }

      public void close() throws IOException {
      }
   }
}
