package com.streamsets.pipeline.stage.connection;

import com.aerospike.client.AerospikeClient;
import com.aerospike.client.AerospikeException;
import com.aerospike.client.Host;
import com.aerospike.client.ResultCode;
import com.aerospike.client.policy.AuthMode;
import com.aerospike.client.policy.ClientPolicy;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.aerospikeclient.AerospikeAuthMode;
import com.streamsets.pipeline.stage.aerospikeclient.AerospikeClientConnection;
import com.streamsets.pipeline.stage.config.AerospikeConfigErrors;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AerospikeClientConnectionUtils {
   private static final Logger LOG = LoggerFactory.getLogger(AerospikeClientConnectionUtils.class);

   private AerospikeClientConnectionUtils() {
   }

   public static void safeAerospikeClientCall(Callable action, Consumer onError) {
      String wrongConfigIfCantConnect = "aerospikeNodes";
      String wrongConfigWhenInvalidNamespace = "namespace";

      try {
         action.call();
      } catch (AerospikeException.Backoff var5) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_05, var5));
      } catch (AerospikeException.BatchRecordArray var6) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_06, var6));
      } catch (AerospikeException.Connection var7) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_00, var7, wrongConfigIfCantConnect));
      } catch (AerospikeException.InvalidNamespace var8) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_07, var8, wrongConfigWhenInvalidNamespace));
      } catch (AerospikeException.InvalidNode var9) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_03, var9, wrongConfigIfCantConnect));
      } catch (AerospikeException.Serialize var10) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_08, var10));
      } catch (AerospikeException.Timeout var11) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_09, var11));
      } catch (AerospikeException var12) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_10, var12));
      } catch (Exception var13) {
         throw new StageException(AerospikeConfigErrors.AEROSPIKE_11, new Object[]{var13});
      }

   }

   public static void verifyAerospikeConnection(AerospikeClientConnection aerospikeConnectionConfig, Consumer onError) {
      boolean isExternalAuthMode = aerospikeConnectionConfig.authMode == AerospikeAuthMode.EXTERNAL;
      if (isExternalAuthMode && !aerospikeConnectionConfig.useTls) {
         onError.accept(new AerospikeError(AerospikeConfigErrors.AEROSPIKE_01, null, "authMode"));
         LOG.error("Error in Aerospike configuration. TLS is required for the external authentication mode.");
      } else {
         ClientPolicy clientPolicy = new ClientPolicy();
         aerospikeConnectionConfig.configureClientPolicyAuth(clientPolicy);
         safeAerospikeClientCall(() -> {
            AerospikeClient ignored = getAerospikeClient(aerospikeConnectionConfig, clientPolicy);
            if (ignored != null) {
               ignored.close();
            }

            return null;
         }, onError);
      }
   }

   public static AerospikeClient getAerospikeClient(AerospikeClientConnection aerospikeConnectionConfig, ClientPolicy clientPolicy) {
      Host[] aerospikeHosts = aerospikeConnectionConfig.getAerospikeHosts();
      if (clientPolicy.authMode == AuthMode.EXTERNAL_INSECURE) {
         LOG.warn("External Insecure authentication mode should only be used in testing environments.");
      }

      return new AerospikeClient(clientPolicy, aerospikeHosts);
   }

   public static class AerospikeError {
      public final AerospikeConfigErrors errorCode;
      public final AerospikeException exception;
      public final String exceptionResultCode;
      public final String detailedErrorMessage;
      public final String configurationName;

      AerospikeError(AerospikeConfigErrors errorCode, AerospikeException e) {
         this.errorCode = errorCode;
         this.exception = e;
         this.exceptionResultCode = ResultCode.getResultString(this.exception.getResultCode());
         this.configurationName = null;
         this.detailedErrorMessage = this.exceptionResultCode + " (" + this.exception.getMessage() + ")";
      }

      AerospikeError(AerospikeConfigErrors errorCode, AerospikeException e, String configurationName) {
         this.errorCode = errorCode;
         this.exception = e;
         this.configurationName = configurationName;
         if (e != null) {
            this.exceptionResultCode = ResultCode.getResultString(this.exception.getResultCode());
            this.detailedErrorMessage = this.exceptionResultCode + " (" + this.exception.getMessage() + ")";
         } else {
            this.exceptionResultCode = null;
            this.detailedErrorMessage = null;
         }

      }
   }
}
