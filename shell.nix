{ pkgs ? import <nixpkgs> { } }:

let
  minecraftLibraries = with pkgs; [
    libGL
    libx11
    libxext
    libxcursor
    libxrandr
    libxrender
    libxxf86vm
    libxtst
    libxi
    alsa-lib
    libpulseaudio
    openal
    fontconfig
    freetype
    zlib
    stdenv.cc.cc.lib
  ];
in
pkgs.mkShell {
  packages = [ pkgs.zulu17 ];
  JAVA_HOME = "${pkgs.zulu17}";

  shellHook = ''
    export LD_LIBRARY_PATH="/run/opengl-driver/lib:${pkgs.lib.makeLibraryPath minecraftLibraries}''${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  '';
}
