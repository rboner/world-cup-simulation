package com.wcsim.seeder.transform;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PositionMapperTest {

    @Test
    void mapsStToAttSt() {
        PositionMapper.Result r = PositionMapper.map("ST");
        assertThat(r.position()).isEqualTo("ATT");
        assertThat(r.subPosition()).isEqualTo("ST");
    }

    @Test
    void mapsLwToAttWg() {
        assertThat(PositionMapper.map("LW").subPosition()).isEqualTo("WG");
        assertThat(PositionMapper.map("RW").subPosition()).isEqualTo("WG");
    }

    @Test
    void mapsCamToMidAm() {
        PositionMapper.Result r = PositionMapper.map("CAM");
        assertThat(r.position()).isEqualTo("MID");
        assertThat(r.subPosition()).isEqualTo("AM");
    }

    @Test
    void mapsCdmToMidDm() {
        assertThat(PositionMapper.map("CDM").subPosition()).isEqualTo("DM");
    }

    @Test
    void mapsCbToDefCb() {
        PositionMapper.Result r = PositionMapper.map("CB");
        assertThat(r.position()).isEqualTo("DEF");
        assertThat(r.subPosition()).isEqualTo("CB");
    }

    @Test
    void mapsFullBacksToDefFb() {
        for (String p : new String[]{"LB", "RB", "LWB", "RWB"}) {
            assertThat(PositionMapper.map(p).subPosition()).as(p).isEqualTo("FB");
        }
    }

    @Test
    void mapsGkToGkGk() {
        PositionMapper.Result r = PositionMapper.map("GK");
        assertThat(r.position()).isEqualTo("GK");
        assertThat(r.subPosition()).isEqualTo("GK");
    }

    @Test
    void handlesCommaSeparatedPrimary() {
        PositionMapper.Result r = PositionMapper.map("LW, ST");
        assertThat(r.position()).isEqualTo("ATT");
        assertThat(r.subPosition()).isEqualTo("WG");
    }

    @Test
    void nullOrBlankFallsBackToMidCm() {
        assertThat(PositionMapper.map(null).subPosition()).isEqualTo("CM");
        assertThat(PositionMapper.map("").subPosition()).isEqualTo("CM");
        assertThat(PositionMapper.map("  ").subPosition()).isEqualTo("CM");
    }
}
