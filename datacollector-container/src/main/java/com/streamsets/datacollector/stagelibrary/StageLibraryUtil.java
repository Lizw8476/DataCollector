package com.streamsets.datacollector.stagelibrary;

import com.google.common.base.Strings;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.RestErrors;
import com.streamsets.datacollector.restapi.bean.RepositoryManifestJson;
import com.streamsets.datacollector.restapi.bean.StageLibrariesJson;
import com.streamsets.datacollector.restapi.bean.StageLibraryManifestJson;
import com.streamsets.datacollector.util.RestException;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.SDCClassLoader;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Response;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.ClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StageLibraryUtil {
   private static final Logger LOG = LoggerFactory.getLogger(StageLibraryUtil.class);
   private static final String NIGHTLY_URL = "http://nightly.streamsets.com/datacollector/";
   private static final String ARCHIVES_URL = "http://archives.streamsets.com/datacollector/";
   private static final String LATEST = "latest";
   private static final String SNAPSHOT = "-SNAPSHOT";
   private static final String TARBALL_PATH = "/tarball/";
   private static final String ENTERPRISE_PATH = "enterprise/";
   private static final String REPOSITORY_MANIFEST_JSON_PATH = "repository.manifest.json";
   private static final String STREAMSETS_LIBS_FOLDER_NAME = "streamsets-libs";
   private static final String STREAMSETS_ROOT_DIR_PREFIX = "streamsets-datacollector-";
   public static final String LEGACY_TARBALL_PATH = "/legacy/";
   public static final String STREAMSETS_LIBS_PATH = "/streamsets-libs/";
   public static final String CONFIG_PACKAGE_MANAGER_REPOSITORY_LINKS = "package.manager.repository.links";

   public static String[] getRepoUrls(String repoLinksStr, String version) {
      String[] repoURLList;
      if (StringUtils.isEmpty(repoLinksStr)) {
         String repoUrl = "http://archives.streamsets.com/datacollector/" + version + "/tarball/";
         String legacyRepoUrl = "http://archives.streamsets.com/datacollector/" + version + "/legacy/";
         if (version.contains("-SNAPSHOT")) {
            repoUrl = "http://nightly.streamsets.com/datacollector/latest/tarball/";
            legacyRepoUrl = "http://nightly.streamsets.com/datacollector/latest/legacy/";
         }

         repoURLList = new String[]{repoUrl, repoUrl + "enterprise/", legacyRepoUrl};
      } else {
         repoURLList = repoLinksStr.split(",");
      }

      return repoURLList;
   }

   public static RepositoryManifestJson getRepositoryManifestFile(String repoUrl) {
      String repoManifestUrl = repoUrl + "repository.manifest.json";
      LOG.info("Reading from Repository Manifest URL: " + repoManifestUrl);
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.property("jersey.config.client.readTimeout", 2000);
      clientConfig.property("jersey.config.client.connectTimeout", 2000);
      RepositoryManifestJson repositoryManifestJson = null;
      String output = "";

      try {
         Response response = ClientBuilder.newClient(clientConfig).target(repoManifestUrl).request().get();

         try {
            InputStream inputStream = (InputStream)response.readEntity(InputStream.class);
            output = IOUtils.toString(inputStream);
            repositoryManifestJson = (RepositoryManifestJson)ObjectMapperFactory.get().readValue(output, RepositoryManifestJson.class);
         } catch (Throwable var9) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (response != null) {
            response.close();
         }
      } catch (Exception var10) {
         LOG.error("Failed to read repository manifest json {}", output, var10);
      }

      return repositoryManifestJson;
   }

   public static StageLibraryManifestJson getStageLibraryManifestJson(String stageLibManifestUrl) {
      StageLibraryManifestJson stageLibManifestJson = null;

      try {
         Response response = ClientBuilder.newClient().target(stageLibManifestUrl).request().get();

         try {
            InputStream inputStream = (InputStream)response.readEntity(InputStream.class);
            stageLibManifestJson = (StageLibraryManifestJson)ObjectMapperFactory.get().readValue(inputStream, StageLibraryManifestJson.class);
         } catch (Throwable var6) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (response != null) {
            response.close();
         }
      } catch (Exception var7) {
         LOG.error("Failed to read stage-lib-manifest.json", var7);
      }

      return stageLibManifestJson;
   }

   public static Map getLibraryUrlList(List repositoryManifestList, Version engineVersion, boolean withStageLibVersion, List libraryIdList) throws RestException {
      Map libraryUrlList = new HashMap();
      List repoManifestList = repositoryManifestList;
      if (repositoryManifestList == null) {
         repoManifestList = Collections.emptyList();
      }

      Iterator var6 = repoManifestList.iterator();

      while(var6.hasNext()) {
         RepositoryManifestJson repositoryManifestJson = (RepositoryManifestJson)var6.next();
         Iterator var8 = repositoryManifestJson.getStageLibraries().iterator();

         while(var8.hasNext()) {
            StageLibrariesJson stageLibrariesJson = (StageLibrariesJson)var8.next();
            if (stageLibrariesJson.getStageLibraryManifest() != null) {
               String key = stageLibrariesJson.getStageLibraryManifest().getStageLibId();
               String lookupKey = key;
               if (withStageLibVersion) {
                  lookupKey = key + ":" + stageLibrariesJson.getStagelibVersion();
               }

               if (libraryIdList.contains(lookupKey)) {
                  StageLibraryManifestJson manifest = stageLibrariesJson.getStageLibraryManifest();
                  String minSdcVersionString = manifest.getStageLibMinSdcVersion();
                  if (!Strings.isNullOrEmpty(minSdcVersionString)) {
                     Version minSdcVersion = null;

                     try {
                        minSdcVersion = new Version(minSdcVersionString);
                     } catch (Exception var16) {
                        LOG.error("Stage library {} version {} min SDC version '{}' is not a valid SDC version", new Object[]{key, stageLibrariesJson.getStagelibVersion(), minSdcVersionString, var16});
                     }

                     if (minSdcVersion != null && !engineVersion.isGreaterOrEqualTo(minSdcVersion)) {
                        throw new RestException(RestErrors.REST_1000, new Object[]{key, stageLibrariesJson.getStagelibVersion(), minSdcVersionString, engineVersion});
                     }
                  }

                  libraryUrlList.put(key, manifest.getStageLibFile());
               }
            }
         }
      }

      if (libraryUrlList.size() != libraryIdList.size()) {
         Set missingStageLibs = new HashSet(libraryIdList);
         missingStageLibs.removeAll(libraryUrlList.keySet());
         throw new RestException(RestErrors.REST_1001, new Object[]{String.join(", ", missingStageLibs)});
      } else {
         return libraryUrlList;
      }
   }

   public static void installStageLibs(String runtimeDir, String version, Map libraryUrlList, StageLibPresenceValidator stageLibPresenceValidator) throws Exception {
      Iterator var4 = libraryUrlList.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry libraryEntry = (Map.Entry)var4.next();
         String libraryId = (String)libraryEntry.getKey();
         String libraryUrl = (String)libraryEntry.getValue();
         LOG.info("Installing stage library {} from {}", libraryId, libraryUrl);
         Response response = ClientBuilder.newClient().target(libraryUrl).request().get();

         try {
            String runtimeDirParent = runtimeDir + "/..";
            String[] runtimeDirStrSplitArr = runtimeDir.split("/");
            String installDirName = runtimeDirStrSplitArr[runtimeDirStrSplitArr.length - 1];
            String tarDirRootName = "streamsets-datacollector-" + version;
            InputStream inputStream = (InputStream)response.readEntity(InputStream.class);
            TarArchiveInputStream myTarFile = new TarArchiveInputStream(new GzipCompressorInputStream(inputStream));
            TarArchiveEntry entry = myTarFile.getNextTarEntry();
            String directory = null;
            stageLibPresenceValidator.assertStageLibNotPresent(libraryId);

            while(entry != null) {
               if (entry.isDirectory()) {
                  entry = myTarFile.getNextTarEntry();
                  if (directory == null) {
                     if (entry.getName().startsWith("streamsets-libs")) {
                        directory = runtimeDir;
                     } else if (!entry.getName().contains("streamsets-libs")) {
                        directory = Paths.get(runtimeDir, "streamsets-libs").toString();
                     } else {
                        directory = runtimeDirParent;
                     }

                     LOG.info("Stage Library Install Root Folder is : {}", directory);
                  }
               } else {
                  File curFile = new File(directory, entry.getName().replace(tarDirRootName, installDirName));
                  File parent = curFile.getParentFile();
                  if (!parent.exists() && !parent.mkdirs()) {
                     throw new RestException(RestErrors.REST_1003, new Object[]{parent.getPath()});
                  }

                  OutputStream out = new FileOutputStream(curFile);
                  IOUtils.copy(myTarFile, out);
                  out.close();
                  entry = myTarFile.getNextTarEntry();
               }
            }

            myTarFile.close();
         } catch (Throwable var21) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var20) {
                  var21.addSuppressed(var20);
               }
            }

            throw var21;
         }

         if (response != null) {
            response.close();
         }
      }

   }

   public static SDCClassLoader getStageLibClassLoader(File stagelibJarsDir) throws MalformedURLException {
      File[] jars = stagelibJarsDir.listFiles((pathname) -> {
         return pathname.getName().toLowerCase().endsWith(".jar");
      });
      if (jars == null) {
         throw new RuntimeException(Utils.format("No jars under StageLibrary directory: {}", new Object[]{stagelibJarsDir}));
      } else {
         List urls = new ArrayList();
         File[] var3 = jars;
         int var4 = jars.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            File jar = var3[var5];
            urls.add(jar.toURI().toURL());
         }

         return SDCClassLoader.getStageClassLoader("type", stagelibJarsDir.getParentFile().getName(), urls, Thread.currentThread().getContextClassLoader(), false);
      }
   }

   public static List getInstalledStageLibClassLoaders(String stageLibDir) throws IOException {
      File[] stageLibFolders = (new File(stageLibDir)).listFiles(File::isDirectory);
      List stageLibClassLoaders = new ArrayList();
      if (stageLibFolders != null && stageLibFolders.length > 0) {
         File[] var3 = stageLibFolders;
         int var4 = stageLibFolders.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            File stageLibFolder = var3[var5];
            stageLibClassLoaders.add(getStageLibClassLoader(new File(stageLibFolder, "lib")));
         }
      }

      return stageLibClassLoaders;
   }

   @FunctionalInterface
   public interface StageLibPresenceValidator {
      void assertStageLibNotPresent(String var1) throws Exception;
   }
}
