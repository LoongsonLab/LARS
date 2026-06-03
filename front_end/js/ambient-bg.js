(function() {
    var SHAPE_COUNT = 6;
    var SPEED = 80;
    var DIRECTION_CHANGE_PROBABILITY = 0.2;
    var DIRECTION_CHECK_INTERVAL = 10;

    var COLORS = [
        'rgba(116, 168, 255, 0.6)',
        'rgba(255, 203, 116, 0.6)',
        'rgba(195, 231, 255, 0.6)',
        'rgba(168, 183, 218, 0.6)',
        'rgba(130, 84, 48, 0.4)',
        'rgba(222, 195, 152, 0.6)',
        'rgba(249, 247, 226, 0.4)',
        'rgba(139, 92, 246, 0.4)',
        'rgba(236, 72, 153, 0.4)',
        'rgba(34, 197, 94, 0.4)'
    ];
    var SHAPE_TYPES = ['circle', 'square', 'rectangle', 'triangle'];

    var shapes = [];
    var container = null;
    var lastTime = 0;
    var animationId = null;

    function randomBetween(min, max) {
        return Math.random() * (max - min) + min;
    }

    function randomAngle() {
        return Math.random() * Math.PI * 2;
    }

    function createCircleSVG(color, size) {
        return '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '"><circle cx="' + (size/2) + '" cy="' + (size/2) + '" r="' + (size/2 - 2) + '" fill="' + color + '"/></svg>';
    }

    function createSquareSVG(color, size) {
        return '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '"><rect x="2" y="2" width="' + (size-4) + '" height="' + (size-4) + '" rx="8" fill="' + color + '"/></svg>';
    }

    function createRectangleSVG(color, width, height) {
        return '<svg width="' + width + '" height="' + height + '" viewBox="0 0 ' + width + ' ' + height + '"><rect x="2" y="2" width="' + (width-4) + '" height="' + (height-4) + '" rx="12" fill="' + color + '"/></svg>';
    }

    function createTriangleSVG(color, size) {
        var half = size / 2;
        return '<svg width="' + size + '" height="' + size + '" viewBox="0 0 ' + size + ' ' + size + '"><polygon points="' + half + ',2 ' + (size-2) + ',' + (size-2) + ' 2,' + (size-2) + '" fill="' + color + '"/></svg>';
    }

    function createShapeSVG(type, color, size, rectWidthMult, rectHeightMult) {
        switch(type) {
            case 'circle':
                return createCircleSVG(color, size);
            case 'square':
                return createSquareSVG(color, size);
            case 'rectangle':
                var width = size * (rectWidthMult || 2);
                var height = size * (rectHeightMult || 0.8);
                return createRectangleSVG(color, width, height);
            case 'triangle':
                return createTriangleSVG(color, size);
            default:
                return createCircleSVG(color, size);
        }
    }

    function getShapeSize(shapeElement) {
        var svg = shapeElement.querySelector('svg');
        if (svg) {
            var w = svg.offsetWidth;
            var h = svg.offsetHeight;
            if (w === 0 || h === 0) {
                w = parseFloat(svg.getAttribute('width')) || 200;
                h = parseFloat(svg.getAttribute('height')) || 200;
            }
            return { width: w, height: h };
        }
        return { width: 200, height: 200 };
    }

    function createShapeData(index) {
        var width = window.innerWidth;
        var height = window.innerHeight;
        var baseSize = Math.min(width, height) * 0.5;

        var typeIndex = Math.floor(Math.random() * SHAPE_TYPES.length);
        var type = SHAPE_TYPES[typeIndex];
        var colorIndex = Math.floor(Math.random() * COLORS.length);
        var color = COLORS[colorIndex];
        var size = baseSize * randomBetween(0.8, 1.2);

        var angle = randomAngle();
        var vx = Math.cos(angle) * SPEED;
        var vy = Math.sin(angle) * SPEED;

        var rotationSpeed = randomBetween(1, 7) * (Math.random() < 0.5 ? 1 : -1);

        var shapeWidth = size;
        var shapeHeight = size;
        var rectWidthMult = 1;
        var rectHeightMult = 1;
        if (type === 'rectangle') {
            rectWidthMult = randomBetween(1.5, 2.5);
            rectHeightMult = randomBetween(0.6, 1);
            shapeWidth = size * rectWidthMult;
            shapeHeight = size * rectHeightMult;
        }

        var x = randomBetween(0, Math.max(0, width - shapeWidth));
        var y = randomBetween(0, Math.max(0, height - shapeHeight));

        return {
            index: index,
            type: type,
            color: color,
            size: size,
            shapeWidth: shapeWidth,
            shapeHeight: shapeHeight,
            rectWidthMult: rectWidthMult,
            rectHeightMult: rectHeightMult,
            x: x,
            y: y,
            vx: vx,
            vy: vy,
            rotation: randomBetween(0, 360),
            rotationSpeed: rotationSpeed,
            elapsedTime: 0,
            lastDirectionCheck: 0
        };
    }

    function createShapeElement(data) {
        var shape = document.createElement('div');
        shape.className = 'ambient-shape';
        shape.innerHTML = createShapeSVG(data.type, data.color, data.size, data.rectWidthMult, data.rectHeightMult);
        shape.style.position = 'absolute';
        shape.style.left = '0px';
        shape.style.top = '0px';
        shape.style.transform = 'translate(' + data.x + 'px, ' + data.y + 'px) rotate(' + data.rotation + 'deg)';
        shape.style.willChange = 'transform';
        return shape;
    }

    function updateShapePosition(data, element, deltaTime) {
        var width = window.innerWidth;
        var height = window.innerHeight;
        var shapeWidth = data.shapeWidth;
        var shapeHeight = data.shapeHeight;

        var dt = deltaTime / 1000;
        data.elapsedTime += dt;

        var timeSinceLastCheck = data.elapsedTime - data.lastDirectionCheck;
        if (timeSinceLastCheck >= DIRECTION_CHECK_INTERVAL) {
            data.lastDirectionCheck = Math.floor(data.elapsedTime / DIRECTION_CHECK_INTERVAL) * DIRECTION_CHECK_INTERVAL;
            if (Math.random() < DIRECTION_CHANGE_PROBABILITY) {
                var newAngle = randomAngle();
                data.vx = Math.cos(newAngle) * SPEED;
                data.vy = Math.sin(newAngle) * SPEED;
            }
        }

        data.x += data.vx * dt;
        data.y += data.vy * dt;

        var centerX = data.x + shapeWidth / 2;
        var centerY = data.y + shapeHeight / 2;

        if (centerX <= 0) {
            data.x = -shapeWidth / 2;
            data.vx = Math.abs(data.vx);
        } else if (centerX >= width) {
            data.x = width - shapeWidth / 2;
            data.vx = -Math.abs(data.vx);
        }

        if (centerY <= 0) {
            data.y = -shapeHeight / 2;
            data.vy = Math.abs(data.vy);
        } else if (centerY >= height) {
            data.y = height - shapeHeight / 2;
            data.vy = -Math.abs(data.vy);
        }

        data.rotation += data.rotationSpeed * dt;

        element.style.transform = 'translate(' + data.x + 'px, ' + data.y + 'px) rotate(' + data.rotation + 'deg)';
    }

    function animate(currentTime) {
        if (lastTime === 0) {
            lastTime = currentTime;
        }
        var deltaTime = Math.min(currentTime - lastTime, 100);
        lastTime = currentTime;

        for (var i = 0; i < shapes.length; i++) {
            var item = shapes[i];
            updateShapePosition(item.data, item.element, deltaTime);
        }

        animationId = requestAnimationFrame(animate);
    }

    function handleResize() {
        var width = window.innerWidth;
        var height = window.innerHeight;

        for (var i = 0; i < shapes.length; i++) {
            var item = shapes[i];
            var shapeWidth = item.data.shapeWidth;
            var shapeHeight = item.data.shapeHeight;

            if (item.data.x + shapeWidth > width) {
                item.data.x = Math.max(0, width - shapeWidth);
            }
            if (item.data.y + shapeHeight > height) {
                item.data.y = Math.max(0, height - shapeHeight);
            }
        }
    }

    function initAmbientBackground() {
        container = document.createElement('div');
        container.className = 'ambient-bg-container';
        container.id = 'ambientBgContainer';

        for (var i = 0; i < SHAPE_COUNT; i++) {
            var data = createShapeData(i);
            var element = createShapeElement(data);
            container.appendChild(element);
            shapes.push({ data: data, element: element });
        }

        document.body.insertBefore(container, document.body.firstChild);

        window.addEventListener('resize', handleResize);

        lastTime = 0;
        animationId = requestAnimationFrame(animate);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initAmbientBackground);
    } else {
        initAmbientBackground();
    }
})();
