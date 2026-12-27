# GOD OF WAR ASCENSION ADRENO

**Experimental, unofficial Android project — by Nando Gaming Test**

> Test build / work in progress. Not affiliated with Sony Interactive Entertainment or Santa Monica Studio.

## About

This project explores an Adreno-focused adaptation of the existing God of War: Ascension Android recompilation project. The goal is better compatibility, frame rates and stability on Snapdragon devices while keeping the original gameplay intact.

## Current experimental build

- Integrated Turnip (Mesa Vulkan driver) for Adreno.
- Redesigned launcher with game-folder and ELF selection.
- Optional graphics performance settings: shadows, MLAA, motion blur and depth of field.
- Resolution and quality presets, including 360p, 540p and 720p.
- Existing game engine preserved; native SPU optimizations are still under investigation.

## First device test

| Device | POCO F5 |
| --- | --- |
| SoC | Snapdragon 7+ Gen 2 |
| GPU | Adreno 725 |
| RAM | 12 GB |
| Driver | Turnip (Mesa) |
| Result | Up to 30 FPS in some scenes with performance patches enabled |

Real gameplay was observed on this device. The tester also reported better stability than their PS3 emulation setup. These are preliminary observations, not a guaranteed average, a controlled benchmark, or a claim of compatibility with every Adreno device.

## Roadmap

- [x] Turnip integration and real gameplay test on POCO F5
- [x] Dedicated launcher and optional performance presets
- [ ] Repeatable benchmarks across scenes and devices
- [ ] Investigate CPU/SPU workload bottlenecks
- [ ] Evaluate further performance and compatibility improvements
- [ ] Consider publishing eligible source changes in the future

## Credits

- [spartansprm / GOW-Ascension-Android](https://github.com/spartansprm/GOW-Ascension-Android) — original Android project and initial build.
- [GoW-Ascension-Recomp contributors](https://github.com/bc160201983/GoW-Ascension-Recomp) — recompilation project and community contributions.
- [Mesa / Turnip developers](https://mesa3d.org/) and [AdrenoTools contributors](https://github.com/bylaws/libadrenotools) — graphics driver and loading infrastructure.
- **Nando Gaming Test** — experimental Adreno integration, launcher and device testing.

God of War and related game assets belong to their respective rights holders.

## Português (Brasil)

Projeto experimental e não oficial, voltado à compatibilidade e ao desempenho de God of War: Ascension no Android com GPUs Adreno.

No primeiro teste da build com os patches de performance, o POCO F5 atingiu **até 30 FPS em alguns cenários**. O teste também apresentou melhor estabilidade na experiência do usuário em comparação com sua configuração de emulação de PS3. Ainda não é uma média de FPS garantida.

Esta página reúne novidades e resultados do projeto. **Não disponibilizamos APK, código-fonte, executáveis recompilados, ELF, ROMs ou arquivos do jogo neste repositório neste momento.** Utilize sua própria cópia legítima do jogo. A publicação de código será avaliada futuramente, respeitando as licenças e os direitos dos projetos originais.
