package com.streamsets.pipeline.stage.origin.hdfs;

import com.google.common.base.Strings;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.dirspooler.filesystem.Offset;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirBaseSource;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirConfigBean;
import com.streamsets.pipeline.lib.dirspooler.filesystem.SpoolDirUtil;
import com.streamsets.pipeline.lib.dirspooler.filesystem.WrappedFileSystem;
import com.streamsets.pipeline.stage.origin.hdfs.spooler.HdfsFileSystem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HdfsSource extends SpoolDirBaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(HdfsSource.class);
   public static final String OFFSET_VERSION = "$com.streamsets.pipeline.stage.origin.hdfs.HdfsSource.offset.version$";
   protected final HdfsSourceConfigBean hdfsSourceConfigBean;

   public HdfsSource(SpoolDirConfigBean conf, HdfsSourceConfigBean hdfsSourceConfigBean) {
      this.conf = conf;
      this.hdfsSourceConfigBean = hdfsSourceConfigBean;
      GROUP_FILE_CONFIG_NAME = Groups.FILES.name();
      GROUPS_POST_PROCESSING_CONFIG_NAME = Groups.POST_PROCESSING.name();
   }

   protected List init() {
      List issuesTemp = new ArrayList();
      this.hdfsSourceConfigBean.init(this.getContext(), issuesTemp);
      if (issuesTemp.isEmpty()) {
         List issues = super.init();
         issuesTemp.addAll(issues);
      }

      return issuesTemp;
   }

   public Map handleLastSourceOffset(Map lastSourceOffset, PushSource.Context context) throws StageException {
      Map offsetMap = new HashMap();
      if (lastSourceOffset != null && lastSourceOffset.size() > 0) {
         String version = lastSourceOffset.get("$com.streamsets.pipeline.stage.origin.hdfs.HdfsSource.offset.version$") == null ? "1" : (String)lastSourceOffset.get("$com.streamsets.pipeline.stage.origin.hdfs.HdfsSource.offset.version$");
         Set key = lastSourceOffset.keySet();
         Iterator iterator = key.iterator();

         while(iterator.hasNext()) {
            String keyString = (String)iterator.next();
            if (!Strings.isNullOrEmpty(keyString) && !keyString.equals("$com.streamsets.pipeline.stage.origin.hdfs.HdfsSource.offset.version$") && !keyString.equals("$com.streamsets.datacollector.pollsource.offset$")) {
               Offset offset = new Offset(version, keyString, (String)lastSourceOffset.get(keyString));
               offsetMap.put(offset.getFile(), offset);
               WrappedFileSystem fs = this.getFs();
               if (this.lastSourceFileName != null) {
                  if (this.useLastModified) {
                     try {
                        if (SpoolDirUtil.compareFiles(fs, SpoolDirUtil.getFileFromOffsetFile(fs, this.spooler.getSpoolDir(), this.lastSourceFileName), SpoolDirUtil.getFileFromOffsetFile(fs, this.spooler.getSpoolDir(), offset.getFile()))) {
                           this.lastSourceFileName = offset.getFile();
                        }
                     } catch (IOException var11) {
                        LOG.debug("Error when checking offsets. Discarding errored file. Last Source File Name: '{}. offset file being compared: '{}'", new Object[]{this.lastSourceFileName, offset.getFile(), var11});
                     }
                  } else if (offset.getFile().compareTo(this.lastSourceFileName) < 0) {
                     this.lastSourceFileName = offset.getFile();
                  }
               } else {
                  this.lastSourceFileName = offset.getFile();
               }
            }
         }
      }

      if (offsetMap.isEmpty()) {
         context.commitOffset("$com.streamsets.pipeline.stage.origin.hdfs.HdfsSource.offset.version$", "1");
         Offset offset = new Offset("1", null);
         offsetMap.put(offset.getFile(), offset);
         this.lastSourceFileName = offset.getFile();
      }

      return offsetMap;
   }

   public WrappedFileSystem getFs() {
      return new HdfsFileSystem(this.conf.filePattern, this.conf.pathMatcherMode, this.conf.processSubdirectories, this.hdfsSourceConfigBean.getFileSystem());
   }
}
