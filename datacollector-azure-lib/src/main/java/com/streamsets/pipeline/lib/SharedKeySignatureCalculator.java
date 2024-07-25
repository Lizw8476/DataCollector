package com.streamsets.pipeline.lib;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

public interface SharedKeySignatureCalculator {
   String getSignature(String var1) throws InvalidKeyException, NoSuchAlgorithmException;
}
