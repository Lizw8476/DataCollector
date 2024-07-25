package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class DefaultFsHelper implements FsHelper {
   private static final Logger LOG = LoggerFactory.getLogger(DefaultFsHelper.class);
   private final Path tempFilePath;
   private final LoadingCache dirPathCache;
   private final Stage.Context context;
   private final String uniquePrefix;
   private final RecordWriterManager recordWriterManager;
   private final ConcurrentLinkedQueue closedPaths;

   DefaultFsHelper(Stage.Context context, String uniquePrefix, ConcurrentLinkedQueue closedPaths, RecordWriterManager recordWriterManager) {
      this.recordWriterManager = recordWriterManager;
      this.context = context;
      this.uniquePrefix = uniquePrefix;
      this.tempFilePath = new Path(recordWriterManager.getTempFileName());
      this.closedPaths = closedPaths;
      this.dirPathCache = CacheBuilder.newBuilder().expireAfterAccess(1L, TimeUnit.MINUTES).build(new CacheLoader<String, Path>() {
         public Path load(String key) throws Exception {
            return new Path(key, DefaultFsHelper.this.tempFilePath);
         }
      });
   }

   public Path getPath(FileSystem fs, Date recordDate, Record record) throws StageException, IOException {
      try {
         return (Path)this.dirPathCache.get(this.recordWriterManager.getDirPath(recordDate, record));
      } catch (ExecutionException var5) {
         if (var5.getCause() instanceof StageException) {
            throw (StageException)var5.getCause();
         } else {
            throw new StageException(Errors.HADOOPFS_24, new Object[]{var5.toString(), var5});
         }
      }
   }

   public void commitOldFiles(FileSystem fs) throws StageException, IOException {
      if (this.context.getLastBatchTime() > 0L) {
         Iterator var2 = this.recordWriterManager.getGlobs().iterator();

         while(true) {
            FileStatus[] globStatus;
            do {
               if (!var2.hasNext()) {
                  return;
               }

               String glob = (String)var2.next();
               LOG.debug("Looking for uncommitted files using glob '{}'", glob);
               globStatus = fs.globStatus(new Path(glob));
            } while(globStatus == null);

            FileStatus[] var5 = globStatus;
            int var6 = globStatus.length;

            for(int var7 = 0; var7 < var6; ++var7) {
               FileStatus status = var5[var7];
               LOG.debug("Found uncommitted file '{}'", status.getPath());
               this.recordWriterManager.renameToFinalName(fs, status.getPath());
            }
         }
      }
   }

   public void handleAlreadyExistingFile(FileSystem fs, Path tempPath) throws StageException, IOException {
      Path path = this.recordWriterManager.renameToFinalName(fs, tempPath);
      LOG.warn("Path[{}] - Found previous file '{}', committing it", tempPath, path);
   }

   public Path renameAndGetPath(FileSystem fs, Path inPath) throws IOException, StageException {
      Path tempPath = Path.getPathWithoutSchemeAndAuthority(inPath);
      Path finalPath = new Path(tempPath.getParent(), (StringUtils.isEmpty(this.uniquePrefix) ? "" : this.uniquePrefix + "_") + UUID.randomUUID().toString() + this.recordWriterManager.getExtension());
      if (!fs.rename(tempPath, finalPath)) {
         throw new IOException(Utils.format("Could not rename '{}' to '{}'", new Object[]{tempPath, finalPath}));
      } else {
         this.closedPaths.add(finalPath);
         return finalPath;
      }
   }

   public OutputStream create(FileSystem fs, Path path) throws IOException {
      return new HflushableWrapperOutputStream(fs.create(path, false));
   }

   public StreamCloseEventHandler getStreamCloseEventHandler() {
      return null;
   }
}
