package com.streamsets.pipeline.lib.dirspooler.client.accessor;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.dirspooler.client.ArchivingOption;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClient;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.Map;

public interface ClientAccessor {
   void init(Stage.Context var1, List var2);

   void validateLocation(Stage.Context var1, List var2, String var3, String var4, String var5);

   void validatePath(Stage.Context var1, List var2, String var3, String var4, String var5);

   String getClientName();

   String getClientLocation();

   boolean objectExists(String var1);

   String getDelimiter();

   String getCommonPrefix();

   String getPrefixPattern();

   Map generateMetadata(String var1);

   Map generateCustomMetadata(String var1);

   Date getLastModified(String var1);

   String getETag(String var1);

   long getSize(String var1);

   InputStream getObjectContent(String var1);

   InputStream getObjectContent(String var1, long var2);

   void deleteObject(String var1);

   void archiveObject(String var1, String var2, String var3, ArchivingOption var4);

   void spool(SpoolerClient var1);
}
