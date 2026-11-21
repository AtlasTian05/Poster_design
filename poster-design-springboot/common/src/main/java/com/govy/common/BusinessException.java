package com.govy.common;
public class BusinessException extends RuntimeException {
 public final int status;
 public BusinessException(int status,String message){super(message);this.status=status;}
 public static void require(boolean ok,int status,String message){if(!ok)throw new BusinessException(status,message);}
}
