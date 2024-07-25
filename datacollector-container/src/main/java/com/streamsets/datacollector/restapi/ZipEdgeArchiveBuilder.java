package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Iterator;
import org.apache.commons.compress.archivers.ArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.io.IOUtils;

public class ZipEdgeArchiveBuilder extends EdgeArchiveBuilder {
   public void finish() throws IOException {
      ZipArchiveOutputStream zipArchiveOutput = new ZipArchiveOutputStream(this.outputStream);

      try {
         ZipArchiveInputStream zipArchiveInput = new ZipArchiveInputStream(new FileInputStream(this.edgeArchive));

         try {
            ZipArchiveEntry entry = zipArchiveInput.getNextZipEntry();

            while(true) {
               if (entry == null) {
                  Iterator var4 = this.pipelineConfigurationList.iterator();

                  while(var4.hasNext()) {
                     PipelineConfigurationJson pipelineConfiguration = (PipelineConfigurationJson)var4.next();
                     this.addArchiveEntry(zipArchiveOutput, pipelineConfiguration, pipelineConfiguration.getPipelineId(), "pipeline.json");
                     this.addArchiveEntry(zipArchiveOutput, pipelineConfiguration.getInfo(), pipelineConfiguration.getPipelineId(), "info.json");
                  }

                  zipArchiveOutput.finish();
                  break;
               }

               zipArchiveOutput.putArchiveEntry(entry);
               IOUtils.copy(zipArchiveInput, zipArchiveOutput);
               zipArchiveOutput.closeArchiveEntry();
               entry = zipArchiveInput.getNextZipEntry();
            }
         } catch (Throwable var8) {
            try {
               zipArchiveInput.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         zipArchiveInput.close();
      } catch (Throwable var9) {
         try {
            zipArchiveOutput.close();
         } catch (Throwable var6) {
            var9.addSuppressed(var6);
         }

         throw var9;
      }

      zipArchiveOutput.close();
   }

   protected void addArchiveEntry(ArchiveOutputStream archiveOutput, Object fileContent, String pipelineId, String fileName) throws IOException {
      File pipelineFile = File.createTempFile(pipelineId, fileName);
      FileOutputStream pipelineOutputStream = new FileOutputStream(pipelineFile);
      ObjectMapperFactory.get().writeValue(pipelineOutputStream, fileContent);
      pipelineOutputStream.flush();
      pipelineOutputStream.close();
      ZipArchiveEntry archiveEntry = new ZipArchiveEntry(pipelineFile, "streamsets-datacollector-edge/data/pipelines/" + pipelineId + "/" + fileName);
      archiveEntry.setSize(pipelineFile.length());
      archiveOutput.putArchiveEntry(archiveEntry);
      IOUtils.copy(new FileInputStream(pipelineFile), archiveOutput);
      archiveOutput.closeArchiveEntry();
   }
}
