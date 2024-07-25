package com.streamsets.datacollector.credential.javakeystore.cli;

import com.streamsets.datacollector.credential.javakeystore.JavaKeyStoreCredentialStore;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "add",
   description = "Add a credential to the Java Keystore Credential Store"
)
public class AddCredentialCommand extends AbstractJKSCommand {
   @Option(
      name = {"-n", "--name"},
      description = "Credential name",
      required = true
   )
   public String name;
   @Option(
      name = {"-c", "--credential"},
      description = "Credential (the password to store)",
      required = true
   )
   public String credential;

   protected void execute(JavaKeyStoreCredentialStore store) {
      store.store(JavaKeyStoreCredentialStore.DEFAULT_SDC_GROUP_AS_LIST, this.name, this.credential);
   }
}
