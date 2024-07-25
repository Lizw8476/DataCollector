package com.streamsets.datacollector.credential.javakeystore.cli;

import com.streamsets.datacollector.credential.javakeystore.JavaKeyStoreCredentialStore;
import io.airlift.airline.Command;
import io.airlift.airline.Option;

@Command(
   name = "delete",
   description = "Delete a credential from the Java Keystore Credential Store"
)
public class DeleteCredentialCommand extends AbstractJKSCommand {
   @Option(
      name = {"-n", "--name"},
      description = "Credential name",
      required = true
   )
   public String name;

   protected void execute(JavaKeyStoreCredentialStore store) {
      store.delete(this.name);
   }
}
