/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 98.70308650920157, "KoPercent": 1.296913490798435};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9869402985074627, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "Kurulum - transfer hesabı B aç"], "isController": false}, {"data": [1.0, 500, 1500, "Kontrol - yatırma hesabı bakiyesi"], "isController": false}, {"data": [1.0, 500, 1500, "Kontrol - hesap A bakiyesi"], "isController": false}, {"data": [1.0, 500, 1500, "Kurulum - yatırma hesabı aç"], "isController": false}, {"data": [1.0, 500, 1500, "Kurulum - transfer hesabı A aç"], "isController": false}, {"data": [0.999927494199536, 500, 1500, "S1 - Bakiye sorgula"], "isController": false}, {"data": [0.0, 500, 1500, "Kontrol - transfer tutarlılığı (A + B = 20000)"], "isController": false}, {"data": [0.9729533226697687, 500, 1500, "S2 - Transfer B -> A 1 TL"], "isController": false}, {"data": [0.0, 500, 1500, "Kontrol - yatırma tutarlılığı (bakiye = 1000 + SUCCESS yatırmalar)"], "isController": false}, {"data": [0.9751557293930175, 500, 1500, "S2 - Transfer A -> B 1 TL"], "isController": false}, {"data": [0.9999277561046092, 500, 1500, "S1 - Para yatır 10 TL"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 27604, 358, 1.296913490798435, 108.58248804521064, 94, 1842, 104.0, 117.0, 128.0, 173.9900000000016, 224.5797874936948, 195.8019968484062, 49.55902539072034], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["Kurulum - transfer hesabı B aç", 1, 0, 0.0, 127.0, 127, 127, 127.0, 127.0, 127.0, 127.0, 7.874015748031496, 6.958968996062992, 1.953125], "isController": false}, {"data": ["Kontrol - yatırma hesabı bakiyesi", 1, 0, 0.0, 266.0, 266, 266, 266.0, 266.0, 266.0, 266.0, 3.7593984962406015, 3.307830122180451, 0.6314614661654135], "isController": false}, {"data": ["Kontrol - hesap A bakiyesi", 1, 0, 0.0, 120.0, 120, 120, 120.0, 120.0, 120.0, 120.0, 8.333333333333334, 7.2509765625, 1.3997395833333335], "isController": false}, {"data": ["Kurulum - yatırma hesabı aç", 1, 0, 0.0, 469.0, 469, 469, 469.0, 469.0, 469.0, 469.0, 2.1321961620469083, 1.9198094349680173, 0.5392957089552239], "isController": false}, {"data": ["Kurulum - transfer hesabı A aç", 1, 0, 0.0, 118.0, 118, 118, 118.0, 118.0, 118.0, 118.0, 8.474576271186441, 7.456634004237289, 2.1020921610169494], "isController": false}, {"data": ["S1 - Bakiye sorgula", 6896, 0, 0.0, 106.56612529002285, 94, 671, 103.0, 117.0, 126.0, 158.02999999999975, 115.63097354036017, 101.5447169275462, 19.422390086857373], "isController": false}, {"data": ["Kontrol - transfer tutarlılığı (A + B = 20000)", 1, 1, 100.0, 113.0, 113, 113, 113.0, 113.0, 113.0, 113.0, 8.849557522123893, 7.70879424778761, 1.4864491150442478], "isController": false}, {"data": ["S2 - Transfer B -> A 1 TL", 6877, 186, 2.7046677330231206, 108.27962774465618, 94, 478, 104.0, 120.0, 128.0, 167.0, 114.89816717624846, 88.86088951786043, 29.061157518211285], "isController": false}, {"data": ["Kontrol - yatırma tutarlılığı (bakiye = 1000 + SUCCESS yatırmalar)", 1, 1, 100.0, 973.0, 973, 973, 973.0, 973.0, 973.0, 973.0, 1.027749229188078, 1287.307096287256, 0.18567735097636176], "isController": false}, {"data": ["S2 - Transfer A -> B 1 TL", 6903, 170, 2.4626973779516153, 109.6391424018546, 94, 1842, 104.0, 121.0, 132.0, 210.0, 114.70969457276746, 88.67957676081791, 29.01348720151052], "isController": false}, {"data": ["S1 - Para yatır 10 TL", 6921, 0, 0.0, 109.63256754804223, 96, 608, 105.0, 122.0, 135.0, 211.11999999999898, 115.33654406985852, 101.61976870927559, 24.10353557709934], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["500/Internal Server Error", 356, 99.44134078212291, 1.289668164034198], "isController": false}, {"data": ["GUNCELLEME KAYBI - Yatirma: 6921 basarili kayit, beklenen bakiye 70210.00, gerceklesen 56080.00, kayip 14130.00 TL", 1, 0.27932960893854747, 0.0036226633821185334], "isController": false}, {"data": ["TOPLAM BAKIYE DEGISTI - Transfer: A=9925.00 B=10134.00 toplam=20059.00 (beklenen 20000.00)", 1, 0.27932960893854747, 0.0036226633821185334], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 27604, 358, "500/Internal Server Error", 356, "GUNCELLEME KAYBI - Yatirma: 6921 basarili kayit, beklenen bakiye 70210.00, gerceklesen 56080.00, kayip 14130.00 TL", 1, "TOPLAM BAKIYE DEGISTI - Transfer: A=9925.00 B=10134.00 toplam=20059.00 (beklenen 20000.00)", 1, "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["Kontrol - transfer tutarlılığı (A + B = 20000)", 1, 1, "TOPLAM BAKIYE DEGISTI - Transfer: A=9925.00 B=10134.00 toplam=20059.00 (beklenen 20000.00)", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": ["S2 - Transfer B -> A 1 TL", 6877, 186, "500/Internal Server Error", 186, "", "", "", "", "", "", "", ""], "isController": false}, {"data": ["Kontrol - yatırma tutarlılığı (bakiye = 1000 + SUCCESS yatırmalar)", 1, 1, "GUNCELLEME KAYBI - Yatirma: 6921 basarili kayit, beklenen bakiye 70210.00, gerceklesen 56080.00, kayip 14130.00 TL", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": ["S2 - Transfer A -> B 1 TL", 6903, 170, "500/Internal Server Error", 170, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
