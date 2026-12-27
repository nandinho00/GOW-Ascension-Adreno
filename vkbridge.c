#define _GNU_SOURCE
#define VK_NO_PROTOTYPES
#include <android/log.h>
#include <dlfcn.h>
#include <pthread.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>
#include <vulkan/vulkan.h>
#include "adrenotools/driver.h"
static void *loader;
static pthread_once_t once=PTHREAD_ONCE_INIT;
static void initialize(void) {
 Dl_info info={0}; char dir[1024];
 if(!dladdr((void *)initialize,&info)||!info.dli_fname){__android_log_print(ANDROID_LOG_ERROR,"ASC-TURNIP","native lib path unavailable");return;}
 if(snprintf(dir,sizeof(dir),"%s",info.dli_fname)>=(int)sizeof(dir))return;
 char *slash=strrchr(dir,'/'); if(!slash)return; slash[1]=0;
 const char *custom_dir=getenv("NANDO_VK_DRIVER_DIR"),*custom_name=getenv("NANDO_VK_DRIVER_NAME");
 char selected_dir[1024]; int use_custom=0;
 if(custom_dir&&custom_name&&strlen(custom_name)>3&&strlen(custom_name)<=120&&
    strspn(custom_name,"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_+.-")==strlen(custom_name)&&
    strcmp(custom_name+strlen(custom_name)-3,".so")==0&&
    (strncmp(custom_dir,"/data/user/",11)==0||strncmp(custom_dir,"/data/data/",11)==0)&&
    strstr(custom_dir,"/files/nando_drivers/")&&!strstr(custom_dir,"..")){
     int n=snprintf(selected_dir,sizeof(selected_dir),"%s/",custom_dir);
     use_custom=n>0&&n<(int)sizeof(selected_dir);
 }
 if(use_custom){
   __android_log_print(ANDROID_LOG_INFO,"ASC-TURNIP","selected imported driver: %s",custom_name);
   loader=adrenotools_open_libvulkan(RTLD_NOW|RTLD_LOCAL,ADRENOTOOLS_DRIVER_CUSTOM,NULL,dir,selected_dir,custom_name,NULL,NULL);
 }else{
   loader=adrenotools_open_libvulkan(RTLD_NOW|RTLD_LOCAL,ADRENOTOOLS_DRIVER_CUSTOM,NULL,dir,dir,"libvulkan_freedreno.so",NULL,NULL);
 }
 __android_log_print(loader?ANDROID_LOG_INFO:ANDROID_LOG_ERROR,"ASC-TURNIP","custom Vulkan loader %s",loader?"opened; check GPU probe":"failed");
}
static void *symbol(const char *name){pthread_once(&once,initialize);return loader?dlsym(loader,name):NULL;}
#define EXPORT __attribute__((visibility("default")))
EXPORT VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL vkGetInstanceProcAddr(VkInstance instance,const char *name){PFN_vkGetInstanceProcAddr f=(PFN_vkGetInstanceProcAddr)symbol("vkGetInstanceProcAddr");return f?f(instance,name):NULL;}
EXPORT VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL vkGetDeviceProcAddr(VkDevice device,const char *name){PFN_vkGetDeviceProcAddr f=(PFN_vkGetDeviceProcAddr)symbol("vkGetDeviceProcAddr");return f?f(device,name):NULL;}
EXPORT VKAPI_ATTR VkResult VKAPI_CALL vkCreateInstance(const VkInstanceCreateInfo *info,const VkAllocationCallbacks *alloc,VkInstance *instance){PFN_vkCreateInstance f=(PFN_vkCreateInstance)symbol("vkCreateInstance");return f?f(info,alloc,instance):VK_ERROR_INITIALIZATION_FAILED;}
EXPORT VKAPI_ATTR VkResult VKAPI_CALL vkEnumerateInstanceVersion(uint32_t *version){PFN_vkEnumerateInstanceVersion f=(PFN_vkEnumerateInstanceVersion)symbol("vkEnumerateInstanceVersion");return f?f(version):VK_ERROR_INITIALIZATION_FAILED;}
EXPORT VKAPI_ATTR VkResult VKAPI_CALL vkEnumerateInstanceExtensionProperties(const char *layer,uint32_t *count,VkExtensionProperties *props){PFN_vkEnumerateInstanceExtensionProperties f=(PFN_vkEnumerateInstanceExtensionProperties)symbol("vkEnumerateInstanceExtensionProperties");return f?f(layer,count,props):VK_ERROR_INITIALIZATION_FAILED;}
EXPORT VKAPI_ATTR VkResult VKAPI_CALL vkEnumerateInstanceLayerProperties(uint32_t *count,VkLayerProperties *props){PFN_vkEnumerateInstanceLayerProperties f=(PFN_vkEnumerateInstanceLayerProperties)symbol("vkEnumerateInstanceLayerProperties");return f?f(count,props):VK_ERROR_INITIALIZATION_FAILED;}
