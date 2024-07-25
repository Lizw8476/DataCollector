package com.streamsets.datacollector.bundles.content;

import com.streamsets.datacollector.bundles.BundleContentGenerator;
import com.streamsets.datacollector.bundles.BundleContentGeneratorDef;
import com.streamsets.datacollector.bundles.BundleContext;
import com.streamsets.datacollector.bundles.BundleWriter;
import com.streamsets.datacollector.log.LogUtils;
import com.streamsets.datacollector.util.ProcessUtil;
import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@BundleContentGeneratorDef(
   name = "Logs",
   description = "Most recent logs.",
   version = 1,
   enabledByDefault = true,
   order = Integer.MAX_VALUE
)
public class LogContentGenerator implements BundleContentGenerator {
   private static final Logger LOG = LoggerFactory.getLogger(LogContentGenerator.class);

   public void generateContent(BundleContext context, BundleWriter writer) throws IOException {
      String DMESG_FILE = "dmesg.txt";
      long availableGcSpace = context.getConfiguration().get("bundle.log.gc_max_size", 52428800L);
      Path gcLog = Paths.get(context.getRuntimeInfo().getLogDir(), "gc.log");
      if (Files.exists(gcLog, new LinkOption[0])) {
         writer.write("", gcLog, Files.size(gcLog) - availableGcSpace);
      }

      long availableHsSpace = context.getConfiguration().get("bundle.log.hs_max_size", 10485760L);
      File dir = new File(context.getRuntimeInfo().getLogDir());
      File[] hsFiles = dir.listFiles(new FilenameFilter() {
         public boolean accept(File dir, String name) {
            return name.startsWith("hs_err");
         }
      });
      if (hsFiles != null) {
         File[] var11 = hsFiles;
         int var12 = hsFiles.length;

         for(int var13 = 0; var13 < var12; ++var13) {
            File hsFile = var11[var13];
            if (availableHsSpace <= 0L) {
               break;
            }

            writer.write("", hsFile.toPath(), hsFile.length() - availableHsSpace);
            availableHsSpace -= hsFile.length();
         }
      }

      try {
         ProcessUtil.Output output = ProcessUtil.executeCommandAndLoadOutput(Arrays.asList("dmesg"), 5L);
         if (output.success) {
            writer.write("dmesg.txt", IOUtils.toInputStream(output.stdout));
         } else {
            writer.write("dmesg.txt", IOUtils.toInputStream(output.stderr));
         }
      } catch (IOException var16) {
         LOG.error("Cannot execute dmesg command {}", var16.getMessage(), var16);
      }

      List logFiles = (List)Arrays.stream(LogUtils.getLogFiles(context.getRuntimeInfo())).sorted((f1, f2) -> {
         return f1.lastModified() < f2.lastModified() ? 1 : -1;
      }).collect(Collectors.toList());
      long availableSpace = context.getConfiguration().get("bundle.log.max_size", 2147483648L);

      File logFile;
      for(Iterator var20 = logFiles.iterator(); var20.hasNext(); availableSpace -= logFile.length()) {
         logFile = (File)var20.next();
         if (availableSpace <= 0L) {
            break;
         }

         writer.write("", logFile.toPath(), logFile.length() - availableSpace);
      }

   }
}
