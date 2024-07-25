package com.streamsets.datacollector.credential.javakeystore.cli;

import com.streamsets.datacollector.credential.javakeystore.JavaKeyStoreCredentialStore;
import io.airlift.airline.Command;
import java.util.Iterator;

@Command(
   name = "list",
   description = "List credentials in the Java Keystore Credential Store"
)
public class ListCredentialsCommand extends AbstractJKSCommand {
   protected void execute(JavaKeyStoreCredentialStore store) {
      System.out.printf("The Java KeyStore '%s' has the following credentials\n", this.storeId);
      System.out.printf("---------------------------------------------------------------\n");
      Iterator var2 = store.getNames().iterator();

      while(var2.hasNext()) {
         String alias = (String)var2.next();
         System.out.printf(" %s\n", alias);
      }

      System.out.printf("---------------------------------------------------------------\n");
   }
}
