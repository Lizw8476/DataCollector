package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.GlobFilePathUtil;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SynchronousFileFinder extends FileFinder {
   private static final Logger LOG = LoggerFactory.getLogger(SynchronousFileFinder.class);
   private final Path globPath;
   private final Path pivotPath;
   private final Path wildcardPath;
   private final Set foundPaths;
   private final DirectoryStream.Filter filter;

   public SynchronousFileFinder(Path globPath, FileFilterOption filterOption) {
      Utils.checkNotNull(globPath, "path");
      Utils.checkArgument(globPath.isAbsolute(), Utils.formatL("Path '{}' must be absolute", new Object[]{globPath}));
      Utils.checkArgument(!globPath.toString().contains("**"), Utils.formatL("Path '{}' canot have double '*' wildcard", new Object[]{globPath}));
      this.globPath = globPath;
      this.pivotPath = GlobFilePathUtil.getPivotPath(globPath);
      this.wildcardPath = GlobFilePathUtil.getWildcardPath(globPath);
      this.foundPaths = Collections.synchronizedSet(new HashSet());
      if (this.wildcardPath == null) {
         this.filter = FileFilterOption.getFilter(this.foundPaths, FileFilterOption.NO_FILTER_OPTION);
      } else {
         this.filter = FileFilterOption.getFilter(this.foundPaths, filterOption);
      }

      LOG.trace("<init>(globPath={})", globPath);
   }

   Path getPivotPath() {
      return this.pivotPath;
   }

   Path getWildcardPath() {
      return this.wildcardPath;
   }

   public Set find() throws IOException {
      Set newFound = new HashSet();
      if (this.getWildcardPath() != null || this.foundPaths.size() == 0) {
         if (this.getWildcardPath() == null) {
            if (Files.exists(this.getPivotPath(), new LinkOption[0]) && Files.isRegularFile(this.getPivotPath(), new LinkOption[0])) {
               newFound.add(this.getPivotPath());
               this.foundPaths.add(this.getPivotPath());
            }
         } else {
            DirectoryStream matches = new GlobDirectoryStream(this.getPivotPath(), this.getWildcardPath(), this.filter);

            try {
               Iterator var3 = matches.iterator();

               while(var3.hasNext()) {
                  Path found = (Path)var3.next();
                  newFound.add(found);
                  this.foundPaths.add(found);
               }
            } catch (Throwable var6) {
               try {
                  matches.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }

               throw var6;
            }

            matches.close();
         }
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace("Found '{}' new files for '{}'", newFound.size(), this.globPath);
      }

      return newFound;
   }

   public boolean forget(Path path) {
      if (LOG.isTraceEnabled()) {
         LOG.trace("Forgetting '{}' for '{}'", path, path);
      }

      return this.foundPaths.remove(path);
   }

   public void close() {
   }
}
