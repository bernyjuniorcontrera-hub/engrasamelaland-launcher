Unicode true
!include "MUI2.nsh"
!define APPNAME "Bejota Studios Launcher"
!define EXENAME "Bejota Studios.exe"
!ifndef VERSION
  !define VERSION "1.2.0"
!endif
!define UNINSTKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\BejotaStudiosLauncher"
!ifndef SRC
  !define SRC "../../dist/win-unpacked"
!endif

Name "${APPNAME}"
Caption "Instalación de ${APPNAME}"
!ifndef OUTFILE
  !define OUTFILE "../../dist/Bejota-Studios-Launcher.exe"
!endif
OutFile "${OUTFILE}"
InstallDir "$LOCALAPPDATA\Programs\${APPNAME}"
InstallDirRegKey HKCU "${UNINSTKEY}" "InstallLocation"
RequestExecutionLevel user
SetCompressor /SOLID lzma
BrandingText "Bejota Studios · Engrasamelaland"
VIProductVersion "${VERSION}.0"
VIAddVersionKey "ProductName" "${APPNAME}"
VIAddVersionKey "FileDescription" "Instalador de ${APPNAME}"
VIAddVersionKey "CompanyName" "Bejota Studios"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "ProductVersion" "${VERSION}"
VIAddVersionKey "LegalCopyright" ""

!define MUI_ICON "icon.ico"
!define MUI_UNICON "icon.ico"
!define MUI_ABORTWARNING
!define MUI_HEADERIMAGE
!define MUI_HEADERIMAGE_RIGHT
!define MUI_HEADERIMAGE_BITMAP "cabecera.bmp"
!define MUI_HEADERIMAGE_UNBITMAP "cabecera.bmp"
!define MUI_WELCOMEFINISHPAGE_BITMAP "lateral.bmp"
!define MUI_UNWELCOMEFINISHPAGE_BITMAP "lateral.bmp"

!define MUI_WELCOMEPAGE_TITLE "Bienvenido a Bejota Studios Launcher"
!define MUI_WELCOMEPAGE_TEXT "Este asistente instalará el launcher de Engrasamelaland en tu PC.$\r$\n$\r$\nCon él se descargan solos Minecraft 1.21.1, Fabric y todos los mods del server la primera vez que le des a JUGAR.$\r$\n$\r$\nPulsa Siguiente para continuar."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_TITLE "¡Listo, todo instalado!"
!define MUI_FINISHPAGE_TEXT "Bejota Studios Launcher quedó instalado. Nos vemos en Engrasamelaland."
!define MUI_FINISHPAGE_RUN "$INSTDIR\${EXENAME}"
!define MUI_FINISHPAGE_RUN_TEXT "Abrir Bejota Studios Launcher"
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "Spanish"

Section "Bejota Studios Launcher (obligatorio)" SecApp
  SectionIn RO
  nsExec::Exec 'taskkill /F /IM "${EXENAME}"'
  Sleep 500
  SetOutPath "$INSTDIR"
  RMDir /r "$INSTDIR\resources"
  File /r "${SRC}\*.*"
  WriteUninstaller "$INSTDIR\Desinstalar ${APPNAME}.exe"
  CreateShortCut "$SMPROGRAMS\Engrasamelaland.lnk" "$INSTDIR\${EXENAME}"
  WriteRegStr HKCU "${UNINSTKEY}" "DisplayName" "${APPNAME}"
  WriteRegStr HKCU "${UNINSTKEY}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "${UNINSTKEY}" "Publisher" "Bejota Studios"
  WriteRegStr HKCU "${UNINSTKEY}" "DisplayIcon" "$INSTDIR\${EXENAME},0"
  WriteRegStr HKCU "${UNINSTKEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINSTKEY}" "UninstallString" '"$INSTDIR\Desinstalar ${APPNAME}.exe"'
  WriteRegDWORD HKCU "${UNINSTKEY}" "EstimatedSize" 400000
  WriteRegDWORD HKCU "${UNINSTKEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINSTKEY}" "NoRepair" 1
SectionEnd

Section "Acceso directo en el escritorio" SecDesk
  CreateShortCut "$DESKTOP\Engrasamelaland.lnk" "$INSTDIR\${EXENAME}"
SectionEnd

!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
  !insertmacro MUI_DESCRIPTION_TEXT ${SecApp} "El launcher de Engrasamelaland."
  !insertmacro MUI_DESCRIPTION_TEXT ${SecDesk} "Pone el icono de Engrasamelaland en el escritorio."
!insertmacro MUI_FUNCTION_DESCRIPTION_END

; En una actualización silenciosa (/S, lanzada por el propio launcher) se vuelve a abrir solo.
Function .onInstSuccess
  IfSilent 0 +2
    Exec '"$INSTDIR\${EXENAME}"'
FunctionEnd

Section "Uninstall"
  nsExec::Exec 'taskkill /F /IM "${EXENAME}"'
  Sleep 500
  Delete "$DESKTOP\Engrasamelaland.lnk"
  Delete "$SMPROGRAMS\Engrasamelaland.lnk"
  RMDir /r "$INSTDIR"
  DeleteRegKey HKCU "${UNINSTKEY}"
SectionEnd
