package com.streamsets.datacollector.credential.vault;

import com.google.common.base.Splitter;
import com.streamsets.datacollector.vault.Vault;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.credential.CredentialStoreDef;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@CredentialStoreDef(
   label = "Vault KeyStore"
)
public class VaultCredentialStore implements CredentialStore {
   private static final Logger LOG = LoggerFactory.getLogger(VaultCredentialStore.class);
   public static final String PATH_KEY_SEPARATOR_PROP = "pathKey.separator";
   public static final String PATH_KEY_SEPARATOR_DEFAULT = "&";
   public static final String SEPARATOR_OPTION = "separator";
   public static final String DELAY_OPTION = "delay";
   public static final String VERSION_OPTION = "version";
   private String pathKeySeparator;
   private Vault vault;

   public List init(CredentialStore.Context context) {
      List issues = new ArrayList();
      this.pathKeySeparator = context.getConfig("pathKey.separator");
      if (this.pathKeySeparator == null) {
         this.pathKeySeparator = "&";
      }

      try {
         this.vault = this.createVault(context);
         this.vault.init();
      } catch (Exception var4) {
         issues.add(context.createConfigIssue(Errors.VAULT_000, new Object[]{context.getId(), var4}));
      }

      return issues;
   }

   protected Vault createVault(CredentialStore.Context context) {
      return new Vault(context);
   }

   public CredentialValue get(String group, String name, String credentialStoreOptions) throws StageException {
      Utils.checkNotNull(group, "group cannot be NULL");
      Utils.checkNotNull(name, "name cannot be NULL");

      try {
         Map optionsMap = Splitter.on(",").omitEmptyStrings().trimResults().withKeyValueSeparator("=").split(credentialStoreOptions);
         String separator = (String)optionsMap.get("separator");
         if (separator == null) {
            separator = this.pathKeySeparator;
         }

         String[] splits = name.split(Pattern.quote(separator), 2);
         if (splits.length != 2) {
            throw new IllegalArgumentException(Utils.format("Vault CredentialStore name '{}' should be <path>{}<key>", new Object[]{name, separator}));
         } else {
            String delayStr = (String)optionsMap.get("delay");
            long delay = delayStr == null ? 0L : Long.parseLong(delayStr);
            VaultCredentialValue credential = new VaultCredentialValue(splits[0], splits[1], delay);
            if (!optionsMap.containsKey("version")) {
               credential.get();
            } else {
               credential.getWithOpts(Integer.parseInt((String)optionsMap.get("version")));
            }

            return credential;
         }
      } catch (Exception var11) {
         throw new StageException(Errors.VAULT_001, new Object[]{name, var11});
      }
   }

   public void destroy() {
      this.vault.destroy();
   }

   class VaultCredentialValue implements CredentialValue {
      private final String path;
      private final String key;
      private final long delay;

      public VaultCredentialValue(String path, String key, long delay) {
         this.path = path;
         this.key = key;
         this.delay = delay;
      }

      public String get() throws StageException {
         VaultCredentialStore.LOG.debug("Getting '{}' delay '{}'", this, this.delay);
         return VaultCredentialStore.this.vault.read(this.path, this.key, this.delay);
      }

      public String getWithOpts(int version) throws StageException {
         VaultCredentialStore.LOG.debug("Getting '{}' delay '{}'", this, this.delay);
         return VaultCredentialStore.this.vault.read(this.path, this.key, this.delay, version);
      }

      public String toString() {
         return "VaultCredentialValue{path='" + this.path + '\'' + ", key='" + this.key + '\'' + '}';
      }
   }
}
