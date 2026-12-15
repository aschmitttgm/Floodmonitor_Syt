/*
 * Flood Monitor web client (jQuery).
 *
 * Every request sends an Accept header (application/json or application/xml).
 * The response is read as plain text and then parsed by a format-specific parser,
 * so JSON and XML both end up in the same JavaScript objects and the same rendering
 * code is used for both formats.
 */
$(function () {
    'use strict';

    const API = 'api/v1';
    const state = {
        format: 'json',
        stationId: null,
        stations: [],
        timer: null,
        pending: 0
    };

    // ---------------------------------------------------------------- helpers

    function esc(value) {
        return $('<div>').text(value == null ? '' : String(value)).html();
    }

    function fmtNumber(value, digits) {
        if (value == null || isNaN(value)) return '–';
        return Number(value).toLocaleString('de-AT', {minimumFractionDigits: digits, maximumFractionDigits: digits});
    }

    function fmtTime(iso) {
        if (!iso) return '–';
        return new Date(iso).toLocaleString('de-AT', {dateStyle: 'short', timeStyle: 'medium'});
    }

    function badge(level) {
        const l = level || 'UNKNOWN';
        return '<span class="badge ' + esc(l) + '">' + esc(l) + '</span>';
    }

    function statusBadge(status) {
        return '<span class="badge status ' + esc(status) + '">' + esc(status || '–') + '</span>';
    }

    function setLoading(delta) {
        state.pending += delta;
        $('#loading').prop('hidden', state.pending <= 0);
    }

    function showError(message) {
        $('#error').text(message).prop('hidden', false);
    }

    function clearError() {
        $('#error').text('').prop('hidden', true);
    }

    // ------------------------------------------------------- format parsers

    /** Reads the text of a direct child element; empty elements become null. */
    function xmlText(el, name) {
        const child = $(el).children(name).first();
        if (child.length === 0) return null;
        const text = child.text().trim();
        return text === '' ? null : text;
    }

    function xmlNumber(el, name) {
        const t = xmlText(el, name);
        return t == null ? null : parseFloat(t);
    }

    const xmlParsers = {
        station: function (el) {
            const loc = $(el).children('location').first();
            return {
                id: xmlText(el, 'id'),
                name: xmlText(el, 'name'),
                river: xmlText(el, 'river'),
                location: {latitude: xmlNumber(loc, 'latitude'), longitude: xmlNumber(loc, 'longitude')},
                normalWaterLevel: xmlNumber(el, 'normalWaterLevel'),
                warningWaterLevel: xmlNumber(el, 'warningWaterLevel'),
                criticalWaterLevel: xmlNumber(el, 'criticalWaterLevel'),
                normalFlowRate: xmlNumber(el, 'normalFlowRate'),
                isActive: xmlText(el, 'isActive') === 'true',
                status: xmlText(el, 'status'),
                currentWarningLevel: xmlText(el, 'currentWarningLevel')
            };
        },
        measurement: function (el) {
            return {
                stationId: xmlText(el, 'stationId'),
                timestamp: xmlText(el, 'timestamp'),
                waterLevel: xmlNumber(el, 'waterLevel'),
                flowRate: xmlNumber(el, 'flowRate'),
                rainfall: xmlNumber(el, 'rainfall'),
                temperature: xmlNumber(el, 'temperature'),
                batteryLevel: xmlNumber(el, 'batteryLevel'),
                status: xmlText(el, 'status'),
                warningLevel: xmlText(el, 'warningLevel')
            };
        },
        alert: function (el) {
            return {
                stationId: xmlText(el, 'stationId'),
                stationName: xmlText(el, 'stationName'),
                river: xmlText(el, 'river'),
                warningLevel: xmlText(el, 'warningLevel'),
                waterLevel: xmlNumber(el, 'waterLevel'),
                timestamp: xmlText(el, 'timestamp'),
                message: xmlText(el, 'message')
            };
        },
        statistics: function (el) {
            return {
                measurementCount: xmlNumber(el, 'measurementCount'),
                minWaterLevel: xmlNumber(el, 'minWaterLevel'),
                maxWaterLevel: xmlNumber(el, 'maxWaterLevel'),
                avgWaterLevel: xmlNumber(el, 'avgWaterLevel'),
                avgFlowRate: xmlNumber(el, 'avgFlowRate'),
                totalRainfall: xmlNumber(el, 'totalRainfall'),
                warningCount: xmlNumber(el, 'warningCount'),
                criticalCount: xmlNumber(el, 'criticalCount')
            };
        }
    };

    /**
     * Converts the raw response text into JavaScript objects.
     * kind: stations | station | latest | measurements | alerts | statistics
     */
    function parse(kind, text, format) {
        if (format === 'json') {
            const data = JSON.parse(text);
            switch (kind) {
                case 'stations': return data.stations || [];
                case 'measurements': return data.measurements || [];
                case 'alerts': return data.alerts || [];
                default: return data;
            }
        }
        const root = $.parseXML(text).documentElement;
        switch (kind) {
            case 'stations': return $(root).children('station').map(function () { return xmlParsers.station(this); }).get();
            case 'station': return xmlParsers.station(root);
            case 'latest': return xmlParsers.measurement(root);
            case 'measurements': return $(root).children('measurement').map(function () { return xmlParsers.measurement(this); }).get();
            case 'alerts': return $(root).children('alert').map(function () { return xmlParsers.alert(this); }).get();
            case 'statistics': return xmlParsers.statistics(root);
        }
        throw new Error('Unknown response kind ' + kind);
    }

    /** Extracts the "message" of an ApiError (JSON or XML). */
    function errorMessage(xhr) {
        if (xhr.status === 0) {
            return 'Der Server ist nicht erreichbar. Läuft die Anwendung?';
        }
        const text = xhr.responseText || '';
        let message = null;
        try {
            message = JSON.parse(text).message;
        } catch (e) {
            try {
                message = $($.parseXML(text).documentElement).children('message').text();
            } catch (ignored) { /* not XML either */ }
        }
        return 'Fehler ' + xhr.status + ': ' + (message || xhr.statusText || 'Unbekannter Fehler');
    }

    /**
     * Sends a GET request with the chosen Accept header and returns a promise
     * with the parsed result.
     */
    function apiGet(path, params, kind) {
        const format = state.format;
        const accept = format === 'xml' ? 'application/xml' : 'application/json';
        const deferred = $.Deferred();
        setLoading(1);
        $.ajax({
            url: API + path,
            data: params || {},
            dataType: 'text',             // parse ourselves -> raw text stays available
            headers: {Accept: accept},
            cache: false
        }).done(function (text, status, xhr) {
            $('#rawResponse').text(prettyRaw(text, format));
            $('#rawFormat').text(format.toUpperCase() + ' · ' + xhr.getResponseHeader('Content-Type'));
            $('#rawUrl').text(this.url);
            try {
                deferred.resolve(parse(kind, text, format));
            } catch (e) {
                deferred.reject('Antwort konnte nicht gelesen werden: ' + e.message);
            }
        }).fail(function (xhr) {
            deferred.reject(errorMessage(xhr));
        }).always(function () {
            setLoading(-1);
        });
        return deferred.promise();
    }

    function prettyRaw(text, format) {
        if (format === 'json') {
            try { return JSON.stringify(JSON.parse(text), null, 2); } catch (e) { return text; }
        }
        // minimal XML pretty print: line break between tags
        return text.replace(/></g, '>\n<');
    }

    // -------------------------------------------------------------- render

    function renderStations(stations) {
        state.stations = stations;
        const $list = $('#stationList').empty();
        if (stations.length === 0) {
            $list.append('<p class="muted">Keine Stationen vorhanden.</p>');
            return;
        }
        stations.forEach(function (s) {
            const $btn = $('<button type="button" class="station">')
                .addClass('level-' + s.currentWarningLevel)
                .toggleClass('selected', s.id === state.stationId)
                .attr('data-id', s.id)
                .html('<span><span class="name">' + esc(s.name) + '</span><br>'
                    + '<span class="meta">' + esc(s.id) + ' · ' + esc(s.river)
                    + (s.isActive ? '' : ' · inaktiv') + '</span></span>'
                    + '<span>' + badge(s.currentWarningLevel) + '</span>');
            $list.append($btn);
        });
    }

    function selectedStation() {
        return state.stations.find(function (s) { return s.id === state.stationId; });
    }

    function renderLatest(m) {
        const s = selectedStation();
        $('#latestStation').text(s ? '– ' + s.name + ' (' + s.river + ')' : '');
        if (!m) {
            $('#latest').html('<p class="muted">Für diese Station liegt keine Messung vor.</p>');
            return;
        }
        const metric = function (label, value, unit) {
            return '<div class="metric"><div class="label">' + label + '</div><div class="value">'
                + value + ' <span class="unit">' + unit + '</span></div></div>';
        };
        let gauge = '';
        if (s) {
            const max = s.criticalWaterLevel * 1.2;
            const pct = function (v) { return Math.min(100, Math.max(0, v / max * 100)); };
            gauge = '<div class="gauge"><div class="gauge-bar">'
                + '<div class="gauge-fill ' + esc(m.warningLevel) + '" style="width:' + pct(m.waterLevel) + '%"></div>'
                + '<div class="gauge-mark" style="left:' + pct(s.warningWaterLevel) + '%" title="Warnwert"></div>'
                + '<div class="gauge-mark" style="left:' + pct(s.criticalWaterLevel) + '%" title="Kritischer Wert"></div>'
                + '</div><div class="gauge-legend"><span>Normal ' + fmtNumber(s.normalWaterLevel, 0) + ' cm</span>'
                + '<span>Warnung ab ' + fmtNumber(s.warningWaterLevel, 0) + ' cm</span>'
                + '<span>Kritisch ab ' + fmtNumber(s.criticalWaterLevel, 0) + ' cm</span></div></div>';
        }
        $('#latest').html(
            metric('Wasserstand', fmtNumber(m.waterLevel, 1), 'cm')
            + metric('Durchfluss', fmtNumber(m.flowRate, 1), 'm³/s')
            + metric('Niederschlag', fmtNumber(m.rainfall, 1), 'mm/h')
            + metric('Temperatur', fmtNumber(m.temperature, 1), '°C')
            + metric('Akkustand', fmtNumber(m.batteryLevel, 0), '%')
            + metric('Warnstufe', badge(m.warningLevel), '')
            + gauge
            + '<p class="muted small" style="grid-column:1/-1;margin:0">Gemessen: ' + fmtTime(m.timestamp)
            + ' · Status ' + statusBadge(m.status) + '</p>');
    }

    function renderAlerts(alerts) {
        const $box = $('#alerts').empty();
        if (alerts.length === 0) {
            $box.html('<p class="muted">Derzeit keine Warnungen.</p>');
            return;
        }
        alerts.forEach(function (a) {
            $box.append('<div class="alert-item ' + esc(a.warningLevel) + '">'
                + '<div class="title">' + badge(a.warningLevel) + ' ' + esc(a.stationName) + ' (' + esc(a.river) + ')</div>'
                + '<div class="small">' + esc(a.message) + ' · ' + fmtTime(a.timestamp) + '</div></div>');
        });
    }

    function renderHistory(measurements) {
        const s = selectedStation();
        const name = s ? s.name : state.stationId;
        const $body = $('#historyBody').empty();
        if (measurements.length === 0) {
            $body.html('<tr><td colspan="8" class="muted">Keine Messwerte für diese Filter gefunden.</td></tr>');
        }
        measurements.forEach(function (m) {
            $body.append('<tr class="row-' + esc(m.warningLevel) + '">'
                + '<td>' + esc(name) + ' <span class="muted small">' + esc(m.stationId) + '</span></td>'
                + '<td>' + fmtTime(m.timestamp) + '</td>'
                + '<td class="num">' + fmtNumber(m.waterLevel, 1) + '</td>'
                + '<td class="num">' + fmtNumber(m.flowRate, 1) + '</td>'
                + '<td class="num">' + fmtNumber(m.rainfall, 1) + '</td>'
                + '<td class="num">' + fmtNumber(m.batteryLevel, 0) + '</td>'
                + '<td>' + statusBadge(m.status) + '</td>'
                + '<td>' + badge(m.warningLevel) + '</td></tr>');
        });
        $('#historyInfo').text(measurements.length + ' Messwerte angezeigt (neueste zuerst)');
    }

    function renderStatistics(st) {
        const item = function (label, value) {
            return '<div class="metric"><div class="label">' + label + '</div><div class="value">' + value + '</div></div>';
        };
        $('#statistics').html(
            item('Messungen', fmtNumber(st.measurementCount, 0))
            + item('Min. Wasserstand', fmtNumber(st.minWaterLevel, 1) + ' cm')
            + item('Max. Wasserstand', fmtNumber(st.maxWaterLevel, 1) + ' cm')
            + item('Ø Wasserstand', fmtNumber(st.avgWaterLevel, 1) + ' cm')
            + item('Ø Durchfluss', fmtNumber(st.avgFlowRate, 1) + ' m³/s')
            + item('Σ Niederschlag', fmtNumber(st.totalRainfall, 1) + ' mm/h')
            + item('Warnungen', fmtNumber(st.warningCount, 0))
            + item('davon kritisch', fmtNumber(st.criticalCount, 0)));
    }

    // ---------------------------------------------------------------- load

    /** Builds the filter parameters; datetime-local values are converted to ISO-8601 (UTC). */
    function filterParams() {
        const params = {};
        const from = $('#from').val();
        const to = $('#to').val();
        if (from) params.from = new Date(from).toISOString();
        if (to) params.to = new Date(to).toISOString();
        if ($('#warningLevel').val()) params.warningLevel = $('#warningLevel').val();
        if ($('#limit').val()) params.limit = $('#limit').val();
        return params;
    }

    function loadStationData() {
        if (!state.stationId) return $.Deferred().resolve().promise();
        const id = encodeURIComponent(state.stationId);
        const params = filterParams();
        const rangeParams = {};
        if (params.from) rangeParams.from = params.from;
        if (params.to) rangeParams.to = params.to;

        const latest = apiGet('/stations/' + id + '/measurements/latest', null, 'latest')
            .then(renderLatest, function (message) {
                renderLatest(null);
                // "no measurement yet" is expected for inactive stations
                return message.indexOf('Fehler 404') === 0 ? $.Deferred().resolve() : $.Deferred().reject(message);
            });
        const stats = apiGet('/stations/' + id + '/statistics', rangeParams, 'statistics').then(renderStatistics);
        const history = apiGet('/stations/' + id + '/measurements', params, 'measurements').then(renderHistory);
        return $.when(latest, stats, history);
    }

    function refresh() {
        clearError();
        const stations = apiGet('/stations', null, 'stations').then(function (list) {
            if (!state.stationId || !list.some(function (s) { return s.id === state.stationId; })) {
                const firstActive = list.find(function (s) { return s.isActive; }) || list[0];
                state.stationId = firstActive ? firstActive.id : null;
            }
            renderStations(list);
            return loadStationData();
        });
        const alerts = apiGet('/alerts', null, 'alerts').then(renderAlerts);
        $.when(stations, alerts)
            .done(function () {
                $('#lastUpdate').text('Zuletzt aktualisiert: ' + new Date().toLocaleTimeString('de-AT')
                    + ' (' + state.format.toUpperCase() + ')');
            })
            .fail(showError);
    }

    function restartTimer() {
        clearInterval(state.timer);
        state.timer = null;
        if ($('#autoRefresh').is(':checked')) {
            state.timer = setInterval(refresh, Number($('#refreshInterval').val()) * 1000);
        }
    }

    // -------------------------------------------------------------- events

    $('#stationList').on('click', '.station', function () {
        state.stationId = $(this).attr('data-id');
        $('.station').removeClass('selected');
        $(this).addClass('selected');
        clearError();
        loadStationData().fail(showError);
    });

    $('input[name=format]').on('change', function () {
        state.format = $(this).val();
        refresh();
    });

    $('#filterForm').on('submit', function (e) {
        e.preventDefault();
        clearError();
        loadStationData().fail(showError);
    });

    $('#resetFilter').on('click', function () {
        $('#from, #to').val('');
        $('#warningLevel').val('');
        $('#limit').val('50');
        clearError();
        loadStationData().fail(showError);
    });

    $('#refreshNow').on('click', refresh);
    $('#autoRefresh, #refreshInterval').on('change', restartTimer);

    // index.html#xml starts directly in XML mode
    if (window.location.hash === '#xml') {
        state.format = 'xml';
        $('input[name=format][value=xml]').prop('checked', true);
    }

    refresh();
    restartTimer();
});
