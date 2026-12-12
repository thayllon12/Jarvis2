use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_com_thayllon_jarvis_MainActivity_nativeCoreStatus(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let status = "Rust core online";
    env.new_string(status).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_thayllon_jarvis_MainActivity_nativePrepareTask(
    mut env: JNIEnv,
    _class: JClass,
    task: JString,
) -> jstring {
    let input: String = env.get_string(&task).map(|s| s.into()).unwrap_or_default();
    let cleaned = input.trim().split_whitespace().collect::<Vec<_>>().join(" ");
    let output = if cleaned.is_empty() {
        "Descreva o objetivo que deseja realizar.".to_string()
    } else {
        format!("Objetivo recebido: {}. Vou dividir a solicitação em etapas verificáveis.", cleaned)
    };
    env.new_string(output).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}
