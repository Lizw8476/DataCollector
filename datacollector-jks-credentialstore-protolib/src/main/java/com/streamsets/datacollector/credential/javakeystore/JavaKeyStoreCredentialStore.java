package com.streamsets.datacollector.credential.javakeystore;

import com.streamsets.pipeline.api.credential.CredentialStoreDef;

@CredentialStoreDef(
   label = "Java KeyStore"
)
public class JavaKeyStoreCredentialStore extends AbstractJavaKeyStoreCredentialStore {
}
