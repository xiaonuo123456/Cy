import 'package:flutter/services.dart';

/// Operit2 内置能力桥接（悬浮窗 + 虚拟后台手机）
/// Android 侧对应：app.operit.embed.virtual.VirtualPhoneBridge
class OperitEmbedBridge {
  static const MethodChannel _ch = MethodChannel('operit/embed');

  static Future<bool> hasOverlayPermission() async {
    return (await _ch.invokeMethod<bool>('hasOverlayPermission')) ?? false;
  }

  static Future<void> requestOverlayPermission() async {
    await _ch.invokeMethod<void>('requestOverlayPermission');
  }

  static Future<void> showFloatingWindow() async {
    await _ch.invokeMethod<void>('showFloatingWindow');
  }

  static Future<void> hideFloatingWindow() async {
    await _ch.invokeMethod<void>('hideFloatingWindow');
  }

  static Future<bool> initVirtualPhone() async {
    return (await _ch.invokeMethod<bool>('initVirtualPhone')) ?? false;
  }

  static Future<String> virtualPhoneStatus() async {
    return (await _ch.invokeMethod<String>('virtualPhoneStatus')) ?? 'unknown';
  }

  static Future<bool> launchVirtualApp(String packageName, {int userId = 0}) async {
    return (await _ch.invokeMethod<bool>('launchVirtualApp', {
          'packageName': packageName,
          'userId': userId,
        })) ??
        false;
  }

  static Future<bool> installVirtualApk(String apkPath, {int userId = 0}) async {
    return (await _ch.invokeMethod<bool>('installVirtualApk', {
          'apkPath': apkPath,
          'userId': userId,
        })) ??
        false;
  }

  static Future<void> openVirtualViewer() async {
    await _ch.invokeMethod<void>('openVirtualViewer');
  }
}
