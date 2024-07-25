package com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpCollectModeValues;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import okhttp3.ResponseBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OkHttpData implements WebClientData {
   private static final Logger logger = LoggerFactory.getLogger(OkHttpData.class);
   private final HttpCollectModeValues mode;
   private final ResponseBody body;

   public OkHttpData(HttpCollectModeValues mode, ResponseBody body) {
      this.mode = mode;
      this.body = body;
   }

   public DataParser parser(WebClientRealm realm) {
      try {
         DataParser var10000;
         switch (this.mode) {
            case Stream:
               var10000 = realm.getParserFactory().getParser("", this.stream(), "0");
               break;
            case Reader:
               var10000 = realm.getParserFactory().getParser("", this.reader());
               break;
            case Bytes:
               var10000 = realm.getParserFactory().getParser("", this.bytes());
               break;
            case String:
               var10000 = realm.getParserFactory().getParser("", this.string());
               break;
            default:
               throw new StageException(WebClientError.WEB_CLIENT_LINK_0002, new Object[]{realm.getConfiguration().responseData().collectMode().name()});
         }

         return var10000;
      } catch (IOException var3) {
         throw DataCollectorErrorResolver.getStageException(var3, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0027, new Object[]{var3.toString()}));
      }
   }

   private InputStream stream() {
      return this.body.byteStream();
   }

   private Reader reader() {
      return this.body.charStream();
   }

   public byte[] bytes() throws IOException {
      byte[] var1;
      try {
         var1 = this.body.bytes();
      } finally {
         this.close();
      }

      return var1;
   }

   private String string() throws IOException {
      String var1;
      try {
         var1 = this.body.string();
      } finally {
         this.close();
      }

      return var1;
   }

   public void close() throws IOException {
      try {
         if (this.body != null) {
            this.body.close();
         }
      } catch (Throwable var2) {
         logger.trace("Unexpected error closing body", var2);
      }

   }
}
