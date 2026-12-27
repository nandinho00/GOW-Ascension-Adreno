# GOD OF WAR ASCENSION ADRENO LITE v1.0

**Experimental, unofficial Android adaptation — by Nando Gaming Test**

> First public source snapshot. Not affiliated with Sony Interactive Entertainment or Santa Monica Studio.

This project explores an Adreno-focused adaptation of the existing God of War: Ascension Android recompilation project, with the goal of better compatibility, frame rates and stability on Snapdragon devices while keeping original gameplay intact.

## What's new in Launcher5

- Integrated Turnip Mesa 27.0.0-devel (dbfb907) in the tested build; selectable custom drivers through AdrenoTools.
- Redesigned launcher, selecting game folders and ELF files, with English and Brazilian Portuguese interface.
- Optional graphics performance settings: dynamic shadows, MLAA, motion blur and depth of field.
- Resolution and quality presets, including 360p, 540p and 720p.
- Save backup, export and import, with validation and automatic backup before restoration.
- Static, unobtrusive project identification during gameplay. The tested build also has a new icon and access to the original diagnostic launcher and its log export.
- Existing game engine preserved; native SPU optimization remains under investigation.

## Compatibility

| Device | POCO F5 |
| --- | --- |
| Architecture | ARM64 |
| SoC | Snapdragon 7+ Gen 2 |
| GPU | Adreno 725 |
| RAM | 12 GB |
| Android | 17 (tested); minimum install API 29 / Android 10 |
| Driver | Turnip (Mesa) |
| Result | Up to 30 FPS in some scenes with performance settings enabled |

Actual gameplay has been observed on the POCO F5. The developer reported a 30-minute crash-free session on Launcher2. Launcher5 was installed and the save export was validated on the device; actual save restoration was tested with sample files, not the player's real saves. Other devices and imported drivers are not yet validated. The result is not a guaranteed average FPS or a claim of universal compatibility.

## Source snapshot

- `launcher/`: launcher, driver import, save management, test code and integration manifest/resource IDs.
- `vkbridge.c`: Vulkan and AdrenoTools integration.
- `licenses/UPSTREAM-MIT.txt`: upstream license and notices.
- `SHA256SUMS.txt`: hashes of the reviewed original snapshot files.

**This repository does not include an APK or a complete buildable game engine.** The snapshot contains the integration layer, not the original Android project's complete native code. The manifest reflects the test build configuration and is not a reviewed production manifest. An independent integration/build procedure and any redistributable binary package remain to be validated.

No proprietary game data, ELF, ROM, game executable, native game-engine binary, embedded driver binary, private signing key, save, or raw log is included. Users must supply their own legitimately acquired game data.

## Roadmap

- [x] Turnip integration and real gameplay test on POCO F5.
- [x] Dedicated bilingual launcher, performance presets and save management.
- [x] Publish original integration source changes.
- [ ] Document a license-compliant integration procedure.
- [ ] Repeatable benchmarks across scenes and devices.
- [ ] Investigate CPU/SPU workload bottlenecks.
- [ ] Further performance and compatibility improvements.

## Credits and license

- [Spartansprm / GOW-Ascension-Android](https://github.com/spartansprm/GOW-Ascension-Android): original Android project.
- [GoW-Ascension-Recomp contributors](https://github.com/bc160201983/GoW-Ascension-Recomp): original recompilation project and community contributions.
- [Mesa / Turnip developers](https://mesa3d.org/) and [AdrenoTools contributors](https://github.com/bylaws/libadrenotools): graphics driver and loading infrastructure.
- **Nando Gaming Test**: experimental Adreno integration, launcher changes, save management and device testing.

Original contributions by Nando Gaming Test are released under the [MIT License](LICENSE). Upstream and third-party materials retain their applicable licenses and copyright notices. God of War and related proprietary game assets belong to their respective rights holders.

## Português (Brasil)

Projeto experimental e não oficial, focado na compatibilidade e no desempenho de God of War: Ascension em GPUs Adreno. O código das nossas alterações foi disponibilizado sob licença MIT, com créditos aos projetos originais.

No POCO F5 (Adreno 725), foram observados **até 30 FPS em determinados cenários**, sem garantia de média constante. A Launcher5 acrescenta opções de drivers, presets gráficos, dois idiomas e gerenciamento de saves. O Android mínimo para instalação é a versão 10, mas a referência física é o Android 17.

**O APK completo ainda não está disponível neste repositório.** Este código é somente a nossa camada de integração. Não fornecemos arquivos do jogo, ELF, motor binário, ROMs, saves ou chaves. Utilize sua própria cópia legítima.
