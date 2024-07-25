package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Iterator;
import org.apache.commons.compress.archivers.ArchiveOutputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.apache.commons.io.IOUtils;

public class TarEdgeArchiveBuilder extends EdgeArchiveBuilder {
   public void finish() throws IOException {
      TarArchiveOutputStream tarArchiveOutput = new TarArchiveOutputStream(new GzipCompressorOutputStream(this.outputStream));

      try {
         TarArchiveInputStream tarArchiveInput = new TarArchiveInputStream(new GzipCompressorInputStream(new FileInputStream(this.edgeArchive)));

         try {
            tarArchiveOutput.setLongFileMode(3);
            TarArchiveEntry entry = tarArchiveInput.getNextTarEntry();

            while(true) {
               if (entry == null) {
                  Iterator var4 = this.pipelineConfigurationList.iterator();

                  while(var4.hasNext()) {
                     PipelineConfigurationJson pipelineConfiguration = (PipelineConfigurationJson)var4.next();
                     this.addArchiveEntry(tarArchiveOutput, pipelineConfiguration, pipelineConfiguration.getPipelineId(), "pipeline.json");
                     this.addArchiveEntry(tarArchiveOutput, pipelineConfiguration.getInfo(), pipelineConfiguration.getPipelineId(), "info.json");
                  }

                  tarArchiveOutput.finish();
                  break;
               }

               tarArchiveOutput.putArchiveEntry(entry);
               IOUtils.copy(tarArchiveInput, tarArchiveOutput);
               tarArchiveOutput.closeArchiveEntry();
               entry = tarArchiveInput.getNextTarEntry();
            }
         } catch (Throwable var8) {
            try {
               tarArchiveInput.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         tarArchiveInput.close();
      } catch (Throwable var9) {
         try {
            tarArchiveOutput.close();
         } catch (Throwable var6) {
            var9.addSuppressed(var6);
         }

         throw var9;
      }

      tarArchiveOutput.close();
   }

   protected void addArchiveEntry(ArchiveOutputStream archiveOutput, Object fileContent, String pipelineId, String fileName) throws IOException {
      File pipelineFile = File.createTempFile(pipelineId, fileName);
      FileOutputStream pipelineOutputStream = new FileOutputStream(pipelineFile);
      ObjectMapperFactory.get().writeValue(pipelineOutputStream, fileContent);
      pipelineOutputStream.flush();
      pipelineOutputStream.close();
      TarArchiveEntry archiveEntry = new TarArchiveEntry(pipelineFile, "streamsets-datacollector-edge/data/pipelines/" + pipelineId + "/" + fileName);
      archiveEntry.setSize(pipelineFile.length());
      archiveOutput.putArchiveEntry(archiveEntry);
      IOUtils.copy(new FileInputStream(pipelineFile), archiveOutput);
      archiveOutput.closeArchiveEntry();
   }
}
