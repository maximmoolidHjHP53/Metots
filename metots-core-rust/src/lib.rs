use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_com_metots_core_sys_RustEngineBridge_ping<'a>(
    env: JNIEnv<'a>, _cls: JClass<'a>,
) -> jstring {
    env.new_string("Metots Rust Engine Active").unwrap().into_raw()
}
