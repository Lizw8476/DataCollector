package com.streamsets.datacollector.credential.javakeystore.cli;

import com.streamsets.datacollector.credential.javakeystore.JavaKeyStoreCredentialStore;

public abstract class AbstractJKSCommand extends AbstractCommand {
   protected JavaKeyStoreCredentialStore createStore() {
      return new JavaKeyStoreCredentialStore();
   }
}
